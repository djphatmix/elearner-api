package ls.co.elearner.teacher.service;

import ls.co.elearner.account.entity.Account;
import ls.co.elearner.account.service.AccountService;
import ls.co.elearner.assessment.dto.PerformanceResponse;
import ls.co.elearner.assessment.dto.PerformanceResponse.PerformanceRowDto;
import ls.co.elearner.assessment.service.AssessmentService;
import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.grade.entity.Grade;
import ls.co.elearner.grade.entity.Group;
import ls.co.elearner.grade.repository.GradeRepository;
import ls.co.elearner.grade.repository.GroupRepository;
import ls.co.elearner.learner.entity.LearnerSlowFlag;
import ls.co.elearner.learner.repository.LearnerSlowFlagRepository;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.profile.enums.Role;
import ls.co.elearner.profile.mapper.ProfileMapper;
import ls.co.elearner.profile.service.ProfileService;
import ls.co.elearner.subject.dto.SubjectTopicUsage;
import ls.co.elearner.subject.dto.SubjectTopicsResponse;
import ls.co.elearner.subject.entity.Subject;
import ls.co.elearner.subject.repository.SubjectRepository;
import ls.co.elearner.subject.service.SubjectService;
import ls.co.elearner.teacher.dto.*;
import ls.co.elearner.term.entity.Term;
import ls.co.elearner.term.repository.TermRepository;
import ls.co.elearner.teacher.entity.Teacher;
import ls.co.elearner.teacher.entity.TeacherQualification;
import ls.co.elearner.teacher.entity.TeacherSpeciality;
import ls.co.elearner.teacher.model.TeacherClass;
import ls.co.elearner.teacher.repository.TeacherRepository;
import ls.co.elearner.timetable.entity.TimetableEntry;
import ls.co.elearner.timetable.repository.TimetableEntryRepository;
import ls.co.elearner.util.UpdateUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import ls.co.elearner.activity.service.ActivityActor;
import ls.co.elearner.activity.service.ActivityService;

@Service
public class TeacherServiceImpl implements TeacherService {

    private static final ZoneId FLAG_ZONE = ZoneId.systemDefault();

    private final TeacherRepository teacherRepository;
    private final ProfileService profileService;
    private final AccountService accountService;
    private final GradeRepository gradeRepository;
    private final GroupRepository groupRepository;
    private final SubjectRepository subjectRepository;
    private final SubjectService subjectService;
    private final TimetableEntryRepository timetableEntryRepository;
    private final LearnerSlowFlagRepository learnerSlowFlagRepository;
    private final ActivityService activityService;
    private final ActivityActor activityActor;
    private final AssessmentService assessmentService;
    private final TermRepository termRepository;

    public TeacherServiceImpl(TeacherRepository teacherRepository,
                              ProfileService profileService,
                              AccountService accountService,
                              GradeRepository gradeRepository,
                              GroupRepository groupRepository,
                              SubjectRepository subjectRepository,
                              SubjectService subjectService,
                              TimetableEntryRepository timetableEntryRepository,
                              LearnerSlowFlagRepository learnerSlowFlagRepository,
                              ActivityService activityService,
                              ActivityActor activityActor,
                              AssessmentService assessmentService,
                              TermRepository termRepository) {
        this.termRepository = termRepository;
        this.assessmentService = assessmentService;
        this.learnerSlowFlagRepository = learnerSlowFlagRepository;
        this.activityService = activityService;
        this.activityActor = activityActor;
        this.timetableEntryRepository = timetableEntryRepository;
        this.subjectService = subjectService;
        this.teacherRepository = teacherRepository;
        this.profileService = profileService;
        this.accountService = accountService;
        this.gradeRepository = gradeRepository;
        this.groupRepository = groupRepository;
        this.subjectRepository = subjectRepository;
    }

    @Override
    @Transactional
    public Teacher addTeacher(CreateTeacherRequest createTeacherRequest) {
        Account account = accountService.getAccount(createTeacherRequest.accountId());

        profileService.checkIfEmailAddressAlreadyExists(createTeacherRequest.emailAddress());
        profileService.checkIfIdentificationNumberAlreadyExists(account.getId(), createTeacherRequest.identificationNumber());

        Profile profile = ProfileMapper.toProfile(createTeacherRequest, account);
        Teacher teacher = new Teacher();
        teacher.setProfile(profile);
        teacher.setGender(createTeacherRequest.gender());
        teacher.setDateOfBirth(createTeacherRequest.dateOfBirth());
        teacher.setEmployeeNumber(createTeacherRequest.employeeNumber());
        Teacher savedTeacher = teacherRepository.save(teacher);
        profileService.issueTemporaryPassword(profile);
        return savedTeacher;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Teacher> listTeachers(Long accountId, Pageable pageable) {
        return teacherRepository.findByProfileAccountId(accountId, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Teacher getTeacherDetails(Long teacherId) {
        return getTeacher(teacherId);
    }

    @Override
    @Transactional
    public Teacher updateTeacher(Long teacherId, UpdateTeacherRequest updateTeacherRequest) {
        Teacher teacher = getTeacher(teacherId);
        Profile profile = teacher.getProfile();

        UpdateUtils.setIfPresent(updateTeacherRequest.firstName(), profile::setFirstName);
        UpdateUtils.setIfPresent(updateTeacherRequest.lastName(), profile::setLastName);
        UpdateUtils.setIfPresent(updateTeacherRequest.emailAddress(), emailAddress -> {
            if (!emailAddress.equalsIgnoreCase(profile.getEmailAddress())) {
                profileService.checkIfEmailAddressAlreadyExists(emailAddress);
                profile.setEmailAddress(emailAddress);
            }
        });
        UpdateUtils.setIfPresent(updateTeacherRequest.contactNumber(), profile::setContactNumber);
        UpdateUtils.setIfPresent(updateTeacherRequest.identificationType(), profile::setIdentificationType);
        UpdateUtils.setIfPresent(updateTeacherRequest.identificationNumber(), identificationNumber -> {
            if (!identificationNumber.equalsIgnoreCase(profile.getIdentificationNumber())) {
                profileService.checkIfIdentificationNumberAlreadyExists(profile.getAccount().getId(), identificationNumber);
                profile.setIdentificationNumber(identificationNumber);
            }
        });
        UpdateUtils.setIfPresent(updateTeacherRequest.title(), teacher::setTitle);
        UpdateUtils.setIfPresent(updateTeacherRequest.gender(), teacher::setGender);
        UpdateUtils.setIfPresent(updateTeacherRequest.dateOfBirth(), teacher::setDateOfBirth);
        UpdateUtils.setIfPresent(updateTeacherRequest.employeeNumber(), teacher::setEmployeeNumber);
        UpdateUtils.setIfPresent(updateTeacherRequest.employmentDate(), teacher::setEmploymentDate);
        UpdateUtils.setIfPresent(updateTeacherRequest.address(), teacher::setAddress);
        UpdateUtils.setIfPresent(updateTeacherRequest.photo(), teacher::setPhoto);
        return teacherRepository.save(teacher);
    }

    @Override
    @Transactional
    public Teacher updatePersonalDetails(Long teacherId, UpdatePersonalDetailsRequest request) {
        Teacher teacher = getTeacher(teacherId);
        Profile profile = teacher.getProfile();

        if (!request.emailAddress().equalsIgnoreCase(profile.getEmailAddress())) {
            profileService.checkIfEmailAddressAlreadyExists(request.emailAddress());
        }
        profile.setFirstName(request.firstName());
        profile.setLastName(request.lastName());
        profile.setEmailAddress(request.emailAddress());
        profile.setContactNumber(request.contactNumber());

        teacher.setTitle(request.title());
        teacher.setGender(request.gender());
        teacher.setDateOfBirth(request.dateOfBirth());
        teacher.setEmployeeNumber(request.employeeNumber());
        teacher.setEmploymentDate(request.employmentDate());
        teacher.setAddress(request.address());
        teacher.setPhoto(request.photo());

        return teacherRepository.save(teacher);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TeacherQualification> getQualifications(Long teacherId) {
        return List.copyOf(getTeacher(teacherId).getQualifications());
    }

    @Override
    @Transactional
    public TeacherQualification addQualification(Long teacherId, TeacherQualificationDto request) {
        Teacher teacher = getTeacher(teacherId);
        TeacherQualification qualification = toQualification(teacher, request);
        teacher.getQualifications().add(qualification);
        teacherRepository.save(teacher);
        return qualification;
    }

    @Override
    @Transactional
    public List<TeacherQualification> replaceQualifications(Long teacherId, List<TeacherQualificationDto> requests) {
        Teacher teacher = getTeacher(teacherId);
        applyQualifications(teacher, requests);
        return List.copyOf(teacherRepository.save(teacher).getQualifications());
    }

    @Override
    @Transactional(readOnly = true)
    public List<TeacherSpeciality> getSpecialities(Long teacherId) {
        return List.copyOf(getTeacher(teacherId).getSpecialities());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Teacher> getSpecialitiesForAccount(Long accountId) {
        return teacherRepository.findAllByProfileAccountId(accountId);
    }

    @Override
    @Transactional
    public List<TeacherSpeciality> replaceSpecialities(Long teacherId, List<TeacherSpecialityDto> requests) {
        Teacher teacher = getTeacher(teacherId);
        Long accountId = teacher.getProfile().getAccount().getId();
        applySpecialities(teacher, requests, accountId);
        return List.copyOf(teacherRepository.save(teacher).getSpecialities());
    }

    @Override
    @Transactional(readOnly = true)
    public List<TeacherClass> getOwnClassAssignments(Long profileId, AuthenticatedUser caller) {
        Teacher teacher = requireAccessibleTeacher(profileId, caller);
        // A teacher's classes come from their timetable lessons (class + subject), so any teacher who
        // captured marks for a class is covered, including substitutes.
        List<TimetableEntry> lessons = timetableEntryRepository.findByTeacherProfileIdOrderByPeriodStartTimeAsc(profileId);
        Map<String, TeacherClass> byClassAndSubject = new LinkedHashMap<>();
        for (TimetableEntry lesson : lessons) {
            String key = lesson.getGroup().getId() + ":" + lesson.getSubject().getId();
            byClassAndSubject.putIfAbsent(key, new TeacherClass(teacher, lesson.getGroup(), lesson.getSubject()));
        }
        return List.copyOf(byClassAndSubject.values());
    }

    @Override
    @Transactional(readOnly = true)
    public List<TeacherClass> getClassesForTeacher(Long teacherId) {
        Teacher teacher = getTeacher(teacherId);
        return classesFromTimetable(teacher);
    }

    private List<TeacherClass> classesFromTimetable(Teacher teacher) {
        List<TimetableEntry> lessons =
                timetableEntryRepository.findByTeacherProfileIdOrderByPeriodStartTimeAsc(teacher.getProfile().getId());
        Map<String, TeacherClass> byClassAndSubject = new LinkedHashMap<>();
        for (TimetableEntry lesson : lessons) {
            String key = lesson.getGroup().getId() + ":" + lesson.getSubject().getId();
            byClassAndSubject.putIfAbsent(key, new TeacherClass(teacher, lesson.getGroup(), lesson.getSubject()));
        }
        return List.copyOf(byClassAndSubject.values());
    }

    @Override
    @Transactional(readOnly = true)
    public List<TimetableEntry> getOwnTimetable(Long profileId, AuthenticatedUser caller) {
        Teacher teacher = requireAccessibleTeacher(profileId, caller);
        return timetableEntryRepository.findByTeacherProfileIdOrderByPeriodStartTimeAsc(teacher.getProfile().getId());
    }

    private Term resolveReferenceTerm(Long accountId, LocalDate today) {
        List<Term> terms = termRepository.findByAccountIdAndYear(accountId, today.getYear(),
                Sort.by("startDate"));
        Term current = terms.stream()
                .filter(term -> !today.isBefore(term.getStartDate())
                        && !today.isAfter(term.getEndDate().toLocalDate()))
                .findFirst()
                .orElse(null);
        if (current != null) {
            return current;
        }
        return terms.stream()
                .filter(term -> term.getEndDate().toLocalDate().isBefore(today))
                .reduce((previous, next) -> next)
                .orElse(null);
    }

    private boolean isFlaggedInTerm(LearnerSlowFlag flag, Term term, boolean lastTermOfYear) {
        LocalDate flaggedOn = flag.getCreatedAt().atZone(FLAG_ZONE).toLocalDate();
        if (flaggedOn.isBefore(term.getStartDate())) {
            return false;
        }
        return !flaggedOn.isAfter(term.getEndDate().toLocalDate()) || lastTermOfYear;
    }

    private boolean isLastTermOfYear(Long accountId, Term term) {
        return termRepository.findByAccountIdAndYear(accountId, term.getYear(), Sort.by("startDate"))
                .stream()
                .reduce((previous, next) -> next)
                .map(last -> last.getId().equals(term.getId()))
                .orElse(false);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SlowLearnerFlagResponse> getOwnSlowLearnerFlags(Long profileId, AuthenticatedUser caller) {
        Teacher teacher = requireAccessibleTeacher(profileId, caller);
        List<LearnerSlowFlag> flags = learnerSlowFlagRepository.findByTeacherIdAndLearnerGroupIdIn(
                teacher.getId(),
                timetableEntryRepository.findByTeacherProfileIdOrderByPeriodStartTimeAsc(teacher.getProfile().getId())
                        .stream()
                        .map(lesson -> lesson.getGroup().getId())
                        .distinct()
                        .toList());
        if (flags.isEmpty()) {
            return List.of();
        }

        LocalDate today = LocalDate.now(FLAG_ZONE);
        Long accountId = teacher.getProfile().getAccount().getId();
        Term referenceTerm = resolveReferenceTerm(accountId, today);
        boolean referenceIsLastTerm = referenceTerm != null && isLastTermOfYear(accountId, referenceTerm);

        Map<String, PerformanceResponse> performanceByPair = new HashMap<>();
        List<SlowLearnerFlagResponse> rows = new ArrayList<>();
        for (LearnerSlowFlag flag : flags) {
            if (referenceTerm != null && !isFlaggedInTerm(flag, referenceTerm, referenceIsLastTerm)) {
                continue;
            }
            Long groupId = flag.getLearner().getGroup().getId();
            Long subjectId = flag.getSubject().getId();
            String cacheKey = groupId + ":" + subjectId + ":" + (referenceTerm == null ? "all" : referenceTerm.getId());
            PerformanceResponse performance = performanceByPair.computeIfAbsent(cacheKey, key -> referenceTerm == null
                    ? assessmentService.getPerformance(teacher.getProfile().getId(), groupId, subjectId, caller)
                    : assessmentService.getTermPerformance(teacher.getProfile().getId(), groupId, subjectId,
                            referenceTerm.getStartDate(), referenceTerm.getEndDate().toLocalDate(), caller));
            BigDecimal classAverage = performance.classAverage() != null ? performance.classAverage().average() : null;
            Long learnerId = flag.getLearner().getId();
            BigDecimal learnerAverage = null;
            String firstName = null;
            String lastName = null;
            for (PerformanceRowDto row : performance.learners()) {
                if (learnerId.equals(row.learnerId())) {
                    learnerAverage = row.average();
                    firstName = row.firstName();
                    lastName = row.lastName();
                    break;
                }
            }
            rows.add(new SlowLearnerFlagResponse(
                    learnerId,
                    firstName,
                    lastName,
                    flag.getLearner().getGroup().getName(),
                    subjectId,
                    flag.getSubject().getName(),
                    learnerAverage,
                    classAverage));
        }
        rows.sort(Comparator.comparing(SlowLearnerFlagResponse::lastName, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(SlowLearnerFlagResponse::firstName, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(SlowLearnerFlagResponse::subjectName, String.CASE_INSENSITIVE_ORDER));
        return rows;
    }

    @Override
    @Transactional(readOnly = true)
    public Teacher getTeacherByProfile(Long profileId, AuthenticatedUser caller) {
        boolean isAdmin = caller.role() == Role.SUPER_ADMIN || caller.role() == Role.ADMIN;
        if (!isAdmin && !profileId.equals(caller.profileId())) {
            throw new ApiException("You can only view your own teacher profile", HttpStatus.FORBIDDEN);
        }
        return teacherRepository.findByProfileId(profileId)
                .orElseThrow(() -> new ApiException("Teacher not found", HttpStatus.NOT_FOUND));
    }

    private Teacher requireAccessibleTeacher(Long profileId, AuthenticatedUser caller) {
        Teacher teacher = teacherRepository.findByProfileId(profileId)
                .orElseThrow(() -> new ApiException("Teacher not found", HttpStatus.NOT_FOUND));
        boolean isAdmin = caller.role() == Role.SUPER_ADMIN || caller.role() == Role.ADMIN;
        if (!isAdmin && !profileId.equals(caller.profileId())) {
            throw new ApiException("You can only view your own classes and timetable", HttpStatus.FORBIDDEN);
        }
        return teacher;
    }

    @Override
    @Transactional(readOnly = true)
    public SubjectTopicsResponse getClassSubjectTopics(Long profileId, AuthenticatedUser caller,
                                                       Long groupId, Long subjectId) {
        Group group = requireTaughtGroup(profileId, caller, groupId, subjectId);
        return subjectService.getSubjectTopics(group.getGrade().getAccount().getId(), subjectId,
                group.getGrade().getId());
    }

    @Override
    @Transactional
    public SubjectTopicUsage addClassSubjectTopic(Long profileId, AuthenticatedUser caller,
                                                  Long groupId, Long subjectId, String name) {
        Group group = requireTaughtGroup(profileId, caller, groupId, subjectId);
        return subjectService.addGradeTopic(group.getGrade().getAccount().getId(), subjectId,
                group.getGrade().getId(), name);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Subject> getTaughtSubjects(Long profileId, AuthenticatedUser caller, Long groupId) {
        requireAccessibleTeacher(profileId, caller);
        return timetableEntryRepository.findByTeacherProfileIdOrderByPeriodStartTimeAsc(profileId)
                .stream()
                .filter(lesson -> lesson.getGroup().getId().equals(groupId))
                .map(TimetableEntry::getSubject)
                .distinct()
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Group requireTaughtGroup(Long profileId, AuthenticatedUser caller, Long groupId, Long subjectId) {
        requireAccessibleTeacher(profileId, caller);
        // Same source as getOwnClassAssignments: the teacher's timetable lessons define their classes.
        if (!timetableEntryRepository.existsByTeacherProfileIdAndGroupIdAndSubjectId(profileId, groupId, subjectId)) {
            throw new ApiException("You do not teach this subject to this class", HttpStatus.FORBIDDEN);
        }
        return groupRepository.findById(groupId)
                .orElseThrow(() -> new ApiException("Class with id " + groupId + " not found", HttpStatus.NOT_FOUND));
    }



    private void applyQualifications(Teacher teacher, List<TeacherQualificationDto> dtos) {
        teacher.getQualifications().clear();
        teacherRepository.flush();
        for (TeacherQualificationDto teacherQualification : dtos) {
            teacher.getQualifications().add(toQualification(teacher, teacherQualification));
        }
    }

    private TeacherQualification toQualification(Teacher teacher, TeacherQualificationDto dto) {
        TeacherQualification qualification = new TeacherQualification();
        qualification.setTeacher(teacher);
        qualification.setQualification(dto.qualification());
        qualification.setInstitution(dto.institution());
        qualification.setFieldOfStudy(dto.fieldOfStudy());
        qualification.setYearCompleted(dto.yearCompleted());
        return qualification;
    }

    private void applySpecialities(Teacher teacher, List<TeacherSpecialityDto> dtos, Long accountId) {
        teacher.getSpecialities().clear();
        teacherRepository.flush();
        for (TeacherSpecialityDto dto : dtos) {
            Subject subject = subjectRepository.findByIdAndAccountId(dto.subjectId(), accountId)
                    .orElseThrow(() -> new ApiException("Subject with id " + dto.subjectId() + " not found", HttpStatus.NOT_FOUND));

            TeacherSpeciality speciality = new TeacherSpeciality();
            speciality.setTeacher(teacher);
            speciality.setSubject(subject);

            Set<Grade> grades = new HashSet<>();
            if (dto.gradeIds() != null) {
                for (Long gradeId : dto.gradeIds()) {
                    grades.add(gradeRepository.findByIdAndAccountId(gradeId, accountId)
                            .orElseThrow(() -> new ApiException("Grade with id " + gradeId + " not found", HttpStatus.NOT_FOUND)));
                }
            }
            speciality.setGrades(grades);
            teacher.getSpecialities().add(speciality);
        }
    }

    @Override
    @Transactional
    public void deleteTeacher(Long teacherId) {
        Teacher teacher = getTeacher(teacherId);
        teacherRepository.delete(teacher);
    }

    public Teacher getTeacher(Long teacherId) {
        return teacherRepository.findById(teacherId)
                .orElseThrow(() -> new ApiException("Teacher with id " + teacherId + " not found", HttpStatus.NOT_FOUND));
    }

}