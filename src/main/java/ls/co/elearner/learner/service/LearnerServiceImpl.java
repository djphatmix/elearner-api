package ls.co.elearner.learner.service;

import ls.co.elearner.account.entity.Account;
import ls.co.elearner.account.repository.AccountRepository;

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
import ls.co.elearner.learner.entity.LearnerSlowFlag;
import ls.co.elearner.learner.mapper.LearnerMapper;
import ls.co.elearner.learner.repository.LearnerGroupAllocationRepository;
import ls.co.elearner.learner.repository.LearnerRepository;
import ls.co.elearner.learner.repository.LearnerSlowFlagRepository;
import ls.co.elearner.auth.security.AuthContext;
import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.profile.enums.IdentificationType;
import ls.co.elearner.profile.enums.Role;
import ls.co.elearner.teacher.entity.Teacher;
import ls.co.elearner.teacher.repository.TeacherRepository;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.profile.mapper.ProfileMapper;
import ls.co.elearner.profile.service.ProfileService;
import ls.co.elearner.subject.entity.Subject;
import ls.co.elearner.subject.repository.SubjectRepository;
import ls.co.elearner.timetable.dto.MyTimetableEntryResponse;
import ls.co.elearner.timetable.repository.TimetableEntryRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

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
    private final TeacherRepository teacherRepository;
    private final LearnerSlowFlagRepository learnerSlowFlagRepository;
    private final SubjectRepository subjectRepository;
    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;

    public LearnerServiceImpl(LearnerRepository learnerRepository,
                              LearnerGroupAllocationRepository learnerGroupAllocationRepository,
                              ProfileService profileService,
                              AccountService accountService,
                              GradeService gradeService,
                              ActivityService activityService,
                              ActivityActor activityActor,
                              TimetableEntryRepository timetableEntryRepository,
                              TeacherRepository teacherRepository,
                              LearnerSlowFlagRepository learnerSlowFlagRepository,
                              SubjectRepository subjectRepository,
                              AccountRepository accountRepository,
                              PasswordEncoder passwordEncoder) {
        this.learnerRepository = learnerRepository;
        this.learnerGroupAllocationRepository = learnerGroupAllocationRepository;
        this.profileService = profileService;
        this.accountService = accountService;
        this.gradeService = gradeService;
        this.activityService = activityService;
        this.activityActor = activityActor;
        this.timetableEntryRepository = timetableEntryRepository;
        this.teacherRepository = teacherRepository;
        this.learnerSlowFlagRepository = learnerSlowFlagRepository;
        this.subjectRepository = subjectRepository;
        this.accountRepository = accountRepository;
        this.passwordEncoder = passwordEncoder;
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
    public Long addLearner(CreateLearnerRequest createLearnerRequest) {
        Account account = accountService.getAccount(createLearnerRequest.accountId());

        String studentNumber = resolveStudentNumber(createLearnerRequest, account.getId());
        String emailAddress = blankToNull(createLearnerRequest.emailAddress()) != null
                ? createLearnerRequest.emailAddress()
                : studentNumber + "@elearner.co.ls";

        profileService.checkIfEmailAddressAlreadyExists(emailAddress);
        profileService.checkIfIdentificationNumberAlreadyExists(account.getId(), createLearnerRequest.identificationNumber());

        Profile profile = ProfileMapper.toProfile(createLearnerRequest, account, emailAddress);
        profile.setPassword(passwordEncoder.encode(createLearnerRequest.identificationNumber()));
        profile.setMustChangePassword(true);
        Group group = resolveGroup(createLearnerRequest.groupId(), account.getId());
        Learner learner = LearnerMapper.toLearner(createLearnerRequest, profile, group);
        learner.setStudentNumber(studentNumber);
        return learnerRepository.save(learner).getProfile().getId();
    }

    private String resolveStudentNumber(CreateLearnerRequest request, Long accountId) {
        String manual = blankToNull(request.studentNumber());
        if (Boolean.TRUE.equals(request.generateStudentNumber()) || manual == null) {
            return generateStudentNumber(accountId);
        }
        if (learnerRepository.existsByStudentNumber(manual)) {
            throw new IllegalArgumentException("Student number " + manual + " is already in use");
        }
        return manual;
    }

    private String generateStudentNumber(Long accountId) {
        Account account = accountRepository.findByIdForUpdate(accountId)
                .orElseThrow(() -> new IllegalArgumentException("Account not found"));
        if (account.getSchoolCode() == null) {
            account.setSchoolCode(resolveUniqueSchoolCode(account.getName()));
        }
        int year = LocalDate.now().getYear();
        int next = account.getStudentNumberCounter();
        String candidate;
        do {
            next++;
            if (next > 99) {
                throw new IllegalArgumentException("Student number sequence exhausted for this school");
            }
            candidate = year + account.getSchoolCode() + String.format("%02d", next);
        } while (learnerRepository.existsByStudentNumber(candidate));
        account.setStudentNumberCounter(next);
        return candidate;
    }

    private String resolveUniqueSchoolCode(String schoolName) {
        String base = schoolNameCode(schoolName);
        String candidate = base;
        int suffix = 0;
        while (accountRepository.existsBySchoolCode(candidate)) {
            suffix++;
            candidate = base + suffix;
        }
        return candidate;
    }

    static String schoolNameCode(String schoolName) {
        StringBuilder consonants = new StringBuilder();
        StringBuilder vowels = new StringBuilder();
        for (char c : schoolName.toUpperCase(Locale.ROOT).toCharArray()) {
            if (c < 'A' || c > 'Z') {
                continue;
            }
            if ("AEIOU".indexOf(c) >= 0) {
                vowels.append(c);
            } else {
                consonants.append(c);
            }
        }
        String letters = consonants.append(vowels).toString();
        StringBuilder code = new StringBuilder(letters.substring(0, Math.min(3, letters.length())));
        int digit = 1;
        while (code.length() < 3) {
            code.append(digit++);
        }
        return code.toString();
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

        if (AuthContext.get() != null && AuthContext.get().role() == Role.TEACHER) {
            if (updateLearnerRequest.slowLearner() != null) {
                if (updateLearnerRequest.subjectId() == null) {
                    throw new ApiException("A subject is required to update the slow learner flag", HttpStatus.FORBIDDEN);
                }
                applySlowLearnerFlag(learner, updateLearnerRequest.slowLearner(), updateLearnerRequest.subjectId());
            }
            applyTeacherPersonalDetails(learner, updateLearnerRequest);
            learnerRepository.save(learner);
            return;
        }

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
        if (updateLearnerRequest.studentNumber() != null
                && !updateLearnerRequest.studentNumber().equals(learner.getStudentNumber())) {
            if (learnerRepository.existsByStudentNumber(updateLearnerRequest.studentNumber())) {
                throw new ApiException("Student number already exists", HttpStatus.CONFLICT);
            }
            learner.setStudentNumber(updateLearnerRequest.studentNumber());
        }
        if (hasGroupChange(updateLearnerRequest)) {
            assignToGroup(learner, requestedGroupId(updateLearnerRequest), profile.getAccount().getId(),
                    updateLearnerRequest.performedBy());
        }
        applyIdentification(profile, updateLearnerRequest);

        learnerRepository.save(learner);
    }

    private void applyIdentification(Profile profile, UpdateLearnerRequest request) {
        if (request.identificationNumber() == null) {
            return;
        }
        String identificationNumber = request.identificationNumber().trim();
        IdentificationType identificationType = request.identificationType() != null
                ? request.identificationType()
                : profile.getIdentificationType();
        if (identificationNumber.equals(profile.getIdentificationNumber())
                && identificationType == profile.getIdentificationType()) {
            return;
        }
        if (identificationType == IdentificationType.ID && !isValidLuhn(identificationNumber)) {
            throw new ApiException("Invalid South African ID number", HttpStatus.BAD_REQUEST);
        }
        profileService.checkIfIdentificationNumberAlreadyExists(profile.getAccount().getId(), identificationNumber);
        boolean usingDefaultPassword = profile.isMustChangePassword();
        profile.setIdentificationType(identificationType);
        profile.setIdentificationNumber(identificationNumber);
        if (usingDefaultPassword) {
            profile.setPassword(passwordEncoder.encode(identificationNumber));
        }
    }

    private boolean isValidLuhn(String value) {
        if (!value.matches("\\d{13}")) {
            return false;
        }
        int sum = 0;
        for (int i = 0; i < value.length(); i++) {
            int digit = value.charAt(value.length() - 1 - i) - '0';
            if (i % 2 == 1) {
                digit *= 2;
                if (digit > 9) {
                    digit -= 9;
                }
            }
            sum += digit;
        }
        return sum % 10 == 0;
    }

    private void applyTeacherPersonalDetails(Learner learner, UpdateLearnerRequest request) {
        Profile profile = learner.getProfile();
        boolean hasPersonalChanges = request.firstName() != null || request.lastName() != null
                || request.emailAddress() != null || request.contactNumber() != null
                || request.gender() != null || request.dateOfBirth() != null || hasGroupChange(request);
        if (!hasPersonalChanges) {
            return;
        }
        if (Boolean.TRUE.equals(request.unassignGroup()) && learner.getGroup() != null) {
            throw new ApiException("Only admins can unassign learners from a class", HttpStatus.FORBIDDEN);
        }
        Long teacherProfileId = AuthContext.get().profileId();
        requireTeacherTeachesGroup(teacherProfileId, learner.getGroup() == null ? null : learner.getGroup().getId());
        if (requestedGroupId(request) != null) {
            requireTeacherTeachesGroup(teacherProfileId, requestedGroupId(request));
        }

        setIfPresent(request.firstName(), profile::setFirstName);
        setIfPresent(request.lastName(), profile::setLastName);
        setIfPresent(request.emailAddress(), emailAddress -> {
            String normalisedEmailAddress = emailAddress.toLowerCase();
            if (!normalisedEmailAddress.equals(profile.getEmailAddress())) {
                profileService.checkIfEmailAddressAlreadyExists(normalisedEmailAddress);
            }
            profile.setEmailAddress(normalisedEmailAddress);
        });
        setIfPresent(request.contactNumber(), profile::setContactNumber);
        setIfPresent(request.gender(), learner::setGender);
        setIfPresent(request.dateOfBirth(), learner::setDateOfBirth);
        if (hasGroupChange(request)) {
            assignToGroup(learner, requestedGroupId(request), profile.getAccount().getId(), request.performedBy());
        }
    }

    private boolean hasGroupChange(UpdateLearnerRequest request) {
        return request.groupId() != null || Boolean.TRUE.equals(request.unassignGroup());
    }

    private Long requestedGroupId(UpdateLearnerRequest request) {
        return Boolean.TRUE.equals(request.unassignGroup()) ? null : request.groupId();
    }

    private void requireTeacherTeachesGroup(Long profileId, Long groupId) {
        if (groupId == null || !timetableEntryRepository.existsByTeacherProfileIdAndGroupId(profileId, groupId)) {
            throw new ApiException("You can only edit learners in classes you teach", HttpStatus.FORBIDDEN);
        }
    }

    private void applySlowLearnerFlag(Learner learner, boolean flagged, Long subjectId) {
        AuthenticatedUser caller = AuthContext.get();
        if (caller == null || caller.role() != Role.TEACHER) {
            throw new ApiException("Only teachers can flag learners as slow learners", HttpStatus.FORBIDDEN);
        }
        Teacher teacher = teacherRepository.findByProfileId(caller.profileId())
                .orElseThrow(() -> new ApiException("Teacher not found", HttpStatus.NOT_FOUND));
        Long groupId = learner.getGroup() == null ? null : learner.getGroup().getId();
        if (groupId == null || !timetableEntryRepository.existsByTeacherProfileIdAndGroupIdAndSubjectId(
                caller.profileId(), groupId, subjectId)) {
            throw new ApiException("You can only flag learners in subjects you teach in their class", HttpStatus.FORBIDDEN);
        }
        Optional<LearnerSlowFlag> existing = learnerSlowFlagRepository.findByLearnerIdAndTeacherIdAndSubjectId(
                learner.getId(), teacher.getId(), subjectId);
        if (flagged && existing.isEmpty()) {
            Subject subject = subjectRepository.findById(subjectId)
                    .orElseThrow(() -> new ApiException("Subject not found", HttpStatus.NOT_FOUND));
            learnerSlowFlagRepository.save(new LearnerSlowFlag(learner, teacher, subject));
        } else if (!flagged && existing.isPresent()) {
            learnerSlowFlagRepository.delete(existing.get());
        }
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
