package ls.co.elearner.learner.service;

import ls.co.elearner.account.entity.Account;

import static ls.co.elearner.util.UpdateUtils.setIfPresent;

import ls.co.elearner.account.service.AccountService;
import ls.co.elearner.activity.service.ActivityActor;
import ls.co.elearner.activity.service.ActivityService;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.grade.entity.Group;
import ls.co.elearner.grade.service.GradeService;
import ls.co.elearner.learner.dto.AllocateLearnersRequest;
import ls.co.elearner.learner.dto.CreateLearnerRequest;
import ls.co.elearner.learner.dto.UpdateLearnerRequest;
import ls.co.elearner.learner.entity.Learner;
import ls.co.elearner.learner.entity.LearnerGroupAllocation;
import ls.co.elearner.learner.mapper.LearnerMapper;
import ls.co.elearner.learner.repository.LearnerGroupAllocationRepository;
import ls.co.elearner.learner.repository.LearnerRepository;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.profile.mapper.ProfileMapper;
import ls.co.elearner.profile.service.ProfileService;
import ls.co.elearner.timetable.dto.MyTimetableEntryResponse;
import ls.co.elearner.timetable.repository.TimetableEntryRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class LearnerServiceImpl implements LearnerService {

    private final LearnerRepository learnerRepository;
    private final LearnerGroupAllocationRepository learnerGroupAllocationRepository;
    private final ProfileService profileService;
    private final AccountService accountService;
    private final GradeService gradeService;
    private final ActivityService activityService;
    private final ActivityActor activityActor;
    private final TimetableEntryRepository timetableEntryRepository;

    public LearnerServiceImpl(LearnerRepository learnerRepository,
                              LearnerGroupAllocationRepository learnerGroupAllocationRepository,
                              ProfileService profileService,
                              AccountService accountService,
                              GradeService gradeService,
                              ActivityService activityService,
                              ActivityActor activityActor,
                              TimetableEntryRepository timetableEntryRepository) {
        this.learnerRepository = learnerRepository;
        this.learnerGroupAllocationRepository = learnerGroupAllocationRepository;
        this.profileService = profileService;
        this.accountService = accountService;
        this.gradeService = gradeService;
        this.activityService = activityService;
        this.activityActor = activityActor;
        this.timetableEntryRepository = timetableEntryRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<MyTimetableEntryResponse> getLearnerTimetable(Long learnerId, Long callerProfileId, boolean staff) {
        Learner learner = getLearner(learnerId);
        if (!staff && !Objects.equals(learner.getProfile().getId(), callerProfileId)) {
            throw new ApiException("You can only view your own timetable", HttpStatus.FORBIDDEN);
        }
        if (learner.getGroup() == null) {
            return List.of();
        }
        return timetableEntryRepository.findByGroupIdOrderByPeriodStartTimeAsc(learner.getGroup().getId())
                .stream()
                .map(entry -> new MyTimetableEntryResponse(
                        entry.getId(),
                        entry.getDayOfWeek(),
                        entry.getPeriod().getName(),
                        entry.getPeriod().getStartTime(),
                        entry.getPeriod().getEndTime(),
                        entry.getSubject().getName(),
                        entry.getTeacher() != null ? entry.getTeacher().getProfile().getFirstName()
                                + " " + entry.getTeacher().getProfile().getLastName() : null,
                        entry.getRoom()))
                .toList();
    }

    @Override
    @Transactional
    public void addLearner(CreateLearnerRequest createLearnerRequest) {
        Account account = accountService.getAccount(createLearnerRequest.accountId());

        profileService.checkIfEmailAddressAlreadyExists(createLearnerRequest.emailAddress());

        Profile profile = ProfileMapper.toProfile(createLearnerRequest, account);
        Group group = resolveGroup(createLearnerRequest.groupId(), account.getId());
        Learner learner = LearnerMapper.toLearner(createLearnerRequest, profile, group);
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
    @Transactional(readOnly = true)
    public List<Learner> listAllocations(Long accountId) {
        return learnerRepository.findByProfileAccountId(accountId);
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
            if (!normalisedEmailAddress.equals(profile.getEmailAddress())) {
                profileService.checkIfEmailAddressAlreadyExists(normalisedEmailAddress);
            }
            profile.setEmailAddress(normalisedEmailAddress);
        });
        setIfPresent(updateLearnerRequest.contactNumber(), profile::setContactNumber);
        setIfPresent(updateLearnerRequest.gender(), learner::setGender);
        setIfPresent(updateLearnerRequest.dateOfBirth(), learner::setDateOfBirth);
        if (updateLearnerRequest.groupId() != null) {
            assignToGroup(learner, updateLearnerRequest.groupId(), profile.getAccount().getId(),
                    updateLearnerRequest.performedBy());
        }

        learnerRepository.save(learner);
    }

    @Override
    @Transactional
    public void allocateLearners(AllocateLearnersRequest allocateLearnersRequest) {
        Map<Long, Integer> allocatedPerGroup = new LinkedHashMap<>();
        Map<Long, String> groupNames = new HashMap<>();
        Long accountId = null;
        for (AllocateLearnersRequest.LearnerAllocation allocation : allocateLearnersRequest.allocations()) {
            Learner learner = getLearner(allocation.learnerId());
            accountId = learner.getProfile().getAccount().getId();
            Group group = assignToGroup(learner, allocation.groupId(), accountId,
                    allocateLearnersRequest.performedBy());
            learnerRepository.save(learner);
            if (group != null) {
                allocatedPerGroup.merge(group.getId(), 1, Integer::sum);
                groupNames.put(group.getId(), group.getName());
            }
        }
        String actor = activityActor.currentUserName();
        for (Map.Entry<Long, Integer> entry : allocatedPerGroup.entrySet()) {
            activityService.record(accountId, actor,
                    "allocated " + entry.getValue() + " learner(s) to " + groupNames.get(entry.getKey()),
                    null);
        }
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
    public Learner getLearnerByProfile(Long profileId) {
        return learnerRepository.findByProfileId(profileId)
                .orElseThrow(() -> new ApiException("Learner for profile " + profileId + " not found", HttpStatus.NOT_FOUND));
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
     * Single path for assigning a learner to a group, so ownership validation and the
     * allocation history trail stay consistent.
     */
    private Group assignToGroup(Learner learner, Long groupId, Long accountId,
                                String performedBy) {
        Group newGroup = resolveGroup(groupId, accountId);
        Group previousGroup = learner.getGroup();
        Long previousGroupId = previousGroup == null ? null : previousGroup.getId();
        if (Objects.equals(previousGroupId, groupId)) {
            return null;
        }

        learner.setGroup(newGroup);

        LearnerGroupAllocation learnerGroupAllocation = new LearnerGroupAllocation();
        learnerGroupAllocation.setLearner(learner);
        learnerGroupAllocation.setPreviousGroup(previousGroup);
        learnerGroupAllocation.setNewGroup(newGroup);
        learnerGroupAllocation.setPerformedBy(blankToNull(performedBy));
        learnerGroupAllocation.setAllocatedAt(Instant.now());
        learnerGroupAllocationRepository.save(learnerGroupAllocation);
        return newGroup;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

}
