package ls.co.elearner.learner.service;

import ls.co.elearner.account.entity.Account;
import static ls.co.elearner.common.util.UpdateUtils.setIfPresent;
import ls.co.elearner.account.service.AccountService;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.grade.entity.Grade;
import ls.co.elearner.grade.entity.Group;
import ls.co.elearner.grade.service.GradeService;
import ls.co.elearner.learner.dto.AllocationFailure;
import ls.co.elearner.learner.dto.BulkAllocateLearnersRequest;
import ls.co.elearner.learner.dto.BulkAllocateLearnersResponse;
import ls.co.elearner.learner.dto.CreateLearnerRequest;
import ls.co.elearner.learner.dto.UpdateLearnerRequest;
import ls.co.elearner.learner.entity.Learner;
import ls.co.elearner.learner.entity.LearnerGroupAllocation;
import ls.co.elearner.learner.enums.AllocationMethod;
import ls.co.elearner.learner.mapper.LearnerMapper;
import ls.co.elearner.learner.repository.LearnerGroupAllocationRepository;
import ls.co.elearner.learner.repository.LearnerRepository;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.profile.mapper.ProfileMapper;
import ls.co.elearner.profile.service.ProfileService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class LearnerServiceImpl implements LearnerService {

    private final LearnerRepository learnerRepository;
    private final LearnerGroupAllocationRepository learnerGroupAllocationRepository;
    private final ProfileService profileService;
    private final AccountService accountService;
    private final GradeService gradeService;

    public LearnerServiceImpl(LearnerRepository learnerRepository,
                              LearnerGroupAllocationRepository learnerGroupAllocationRepository,
                              ProfileService profileService,
                              AccountService accountService,
                              GradeService gradeService) {
        this.learnerRepository = learnerRepository;
        this.learnerGroupAllocationRepository = learnerGroupAllocationRepository;
        this.profileService = profileService;
        this.accountService = accountService;
        this.gradeService = gradeService;
    }

    @Override
    @Transactional
    public void addLearner(CreateLearnerRequest createLearnerRequest) {
        Account account = accountService.getAccount(createLearnerRequest.accountId());

        String normalisedEmailAddress = createLearnerRequest.emailAddress().toLowerCase();
        if (profileService.isEmailAddressInUse(normalisedEmailAddress)) {
            throw new ApiException("Email address is already in use", HttpStatus.CONFLICT);
        }

        String admissionNumber = createLearnerRequest.admissionNumber();
        if (learnerRepository.existsByAdmissionNumber(admissionNumber)) {
            throw new ApiException("Admission number is already in use", HttpStatus.CONFLICT);
        }

        Profile profile = ProfileMapper.toProfile(createLearnerRequest, account);
        Group group = resolveGroup(createLearnerRequest.groupId(), account.getId());
        Learner learner = LearnerMapper.toLearner(createLearnerRequest, profile, admissionNumber, group);
        learnerRepository.save(learner);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Learner> listLearners(Long accountId, Long gradeId, Long groupId, Boolean unassignedOnly, Pageable pageable) {
        if (Boolean.TRUE.equals(unassignedOnly)) {
            return learnerRepository.findByProfileAccountIdAndGroupIsNull(accountId, pageable);
        }
        if (groupId != null) {
            return learnerRepository.findByProfileAccountIdAndGroupId(accountId, groupId, pageable);
        }
        if (gradeId != null) {
            return learnerRepository.findByProfileAccountIdAndGroupGradeId(accountId, gradeId, pageable);
        }
        return learnerRepository.findByProfileAccountId(accountId, pageable);
    }

    @Override
    @Transactional
    public void updateLearner(Long learnerId, UpdateLearnerRequest updateLearnerRequest) {
        Learner learner = getLearner(learnerId);
        Profile profile = learner.getProfile();

        setIfPresent(updateLearnerRequest.firstName(), profile::setFirstName);
        setIfPresent(updateLearnerRequest.lastName(), profile::setLastName);
        setIfPresent(updateLearnerRequest.emailAddress(), emailAddress -> {
            String normalisedEmailAddress = emailAddress.toLowerCase();
            if (!normalisedEmailAddress.equals(profile.getEmailAddress())
                    && profileService.isEmailAddressInUse(normalisedEmailAddress)) {
                throw new ApiException("Email address is already in use", HttpStatus.CONFLICT);
            }
            profile.setEmailAddress(normalisedEmailAddress);
        });
        setIfPresent(updateLearnerRequest.contactNumber(), profile::setContactNumber);
        setIfPresent(updateLearnerRequest.admissionNumber(), admissionNumber -> {
            if (!admissionNumber.equals(learner.getAdmissionNumber())
                    && learnerRepository.existsByAdmissionNumber(admissionNumber)) {
                throw new ApiException("Admission number is already in use", HttpStatus.CONFLICT);
            }
            learner.setAdmissionNumber(admissionNumber);
        });
        setIfPresent(updateLearnerRequest.gender(), learner::setGender);
        setIfPresent(updateLearnerRequest.dateOfBirth(), learner::setDateOfBirth);
        setIfPresent(updateLearnerRequest.photo(), photo -> learner.setPhoto(blankToNull(photo)));
        if (updateLearnerRequest.groupId() != null) {
            reassignGroup(learner, updateLearnerRequest.groupId(), profile.getAccount().getId(),
                    AllocationMethod.SINGLE, updateLearnerRequest.performedBy());
        }

        learnerRepository.save(learner);
    }

    @Override
    @Transactional
    public BulkAllocateLearnersResponse bulkAllocate(Long gradeId, Long groupId, BulkAllocateLearnersRequest request) {
        Grade grade = gradeService.getGrade(gradeId);
        Long accountId = grade.getAccount().getId();

        Group group = gradeService.getGroupForAccount(groupId, accountId);
        if (!group.getGrade().getId().equals(gradeId)) {
            throw new ApiException("Group " + groupId + " does not belong to grade " + gradeId, HttpStatus.NOT_FOUND);
        }

        Set<Long> requestedIds = Set.copyOf(request.learnerIds());
        List<Learner> learners = learnerRepository.findByIdInAndProfileAccountId(List.copyOf(requestedIds), accountId);
        Set<Long> foundIds = learners.stream().map(Learner::getId).collect(Collectors.toSet());

        List<AllocationFailure> failures = new ArrayList<>();
        for (Long requestedId : requestedIds) {
            if (!foundIds.contains(requestedId)) {
                failures.add(new AllocationFailure(requestedId, "Learner not found for this account"));
            }
        }

        List<Long> allocatedIds = new ArrayList<>();
        for (Learner learner : learners) {
            reassignGroup(learner, groupId, accountId, AllocationMethod.BULK, request.performedBy());
            learnerRepository.save(learner);
            allocatedIds.add(learner.getId());
        }

        return new BulkAllocateLearnersResponse(allocatedIds, failures);
    }

    @Override
    @Transactional
    public void deleteLearner(Long learnerId) {
        Learner learner = getLearner(learnerId);
        learnerRepository.delete(learner);
    }

    @Override
    @Transactional(readOnly = true)
    public Learner getLearner(Long learnerId) {
        return learnerRepository.findById(learnerId)
                .orElseThrow(() -> new ApiException("Learner with id " + learnerId + " not found", HttpStatus.NOT_FOUND));
    }

    @Override
    @Transactional(readOnly = true)
    public List<LearnerGroupAllocation> listAllocationHistory(Long learnerId) {
        getLearner(learnerId);
        return learnerGroupAllocationRepository.findByLearnerIdOrderByAllocatedAtDesc(learnerId);
    }

    private Group resolveGroup(Long groupId, Long accountId) {
        if (groupId == null) {
            return null;
        }
        return gradeService.getGroupForAccount(groupId, accountId);
    }

    /**
     * Single path shared by the learner-details "group" field and the bulk allocation
     * endpoint, so ownership validation and the allocation history trail stay consistent.
     */
    private void reassignGroup(Learner learner, Long newGroupId, Long accountId,
                               AllocationMethod method, String performedBy) {
        Group newGroup = resolveGroup(newGroupId, accountId);
        Group previousGroup = learner.getGroup();
        Long previousGroupId = previousGroup == null ? null : previousGroup.getId();
        if (Objects.equals(previousGroupId, newGroupId)) {
            return;
        }

        learner.setGroup(newGroup);

        LearnerGroupAllocation learnerGroupAllocation = new LearnerGroupAllocation();
        learnerGroupAllocation.setLearner(learner);
        learnerGroupAllocation.setAccount(accountService.getAccount(accountId));
        learnerGroupAllocation.setPreviousGroup(previousGroup);
        learnerGroupAllocation.setNewGroup(newGroup);
        learnerGroupAllocation.setAllocationMethod(method);
        learnerGroupAllocation.setPerformedBy(blankToNull(performedBy));
        learnerGroupAllocation.setAllocatedAt(Instant.now());
        learnerGroupAllocationRepository.save(learnerGroupAllocation);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

}
