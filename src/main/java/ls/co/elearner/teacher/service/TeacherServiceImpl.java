package ls.co.elearner.teacher.service;

import ls.co.elearner.account.entity.Account;
import ls.co.elearner.account.service.AccountService;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.grade.entity.Grade;
import ls.co.elearner.grade.entity.Group;
import ls.co.elearner.grade.repository.GradeRepository;
import ls.co.elearner.grade.repository.GroupRepository;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.profile.mapper.ProfileMapper;
import ls.co.elearner.profile.service.ProfileService;
import ls.co.elearner.subject.entity.Subject;
import ls.co.elearner.subject.repository.SubjectRepository;
import ls.co.elearner.teacher.dto.CreateTeacherRequest;
import ls.co.elearner.teacher.dto.TeacherClassAssignmentRequest;
import ls.co.elearner.teacher.dto.TeacherClassAssignmentResponse;
import ls.co.elearner.teacher.dto.TeacherDetailResponse;
import ls.co.elearner.teacher.dto.TeacherQualificationDto;
import ls.co.elearner.teacher.dto.TeacherSpecialityDto;
import ls.co.elearner.teacher.dto.UpdatePersonalDetailsRequest;
import ls.co.elearner.teacher.dto.UpdateTeacherRequest;
import ls.co.elearner.teacher.entity.Teacher;
import ls.co.elearner.teacher.entity.TeacherClassAssignment;
import ls.co.elearner.teacher.entity.TeacherQualification;
import ls.co.elearner.teacher.entity.TeacherSpeciality;
import ls.co.elearner.teacher.mapper.TeacherMapper;
import ls.co.elearner.teacher.repository.TeacherRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Service
public class TeacherServiceImpl implements TeacherService {

    private final TeacherRepository teacherRepository;
    private final ProfileService profileService;
    private final AccountService accountService;
    private final GradeRepository gradeRepository;
    private final GroupRepository groupRepository;
    private final SubjectRepository subjectRepository;

    public TeacherServiceImpl(TeacherRepository teacherRepository,
                              ProfileService profileService,
                              AccountService accountService,
                              GradeRepository gradeRepository,
                              GroupRepository groupRepository,
                              SubjectRepository subjectRepository) {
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

        Profile profile = ProfileMapper.toProfile(createTeacherRequest, account);
        Teacher teacher = new Teacher();
        teacher.setProfile(profile);
        return teacherRepository.save(teacher);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Teacher> listTeachers(Long accountId, Pageable pageable) {
        return teacherRepository.findByProfileAccountId(accountId, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public TeacherDetailResponse getTeacherDetails(Long teacherId) {
        return TeacherMapper.toDetailResponse(getTeacher(teacherId));
    }

    @Override
    @Transactional
    public TeacherDetailResponse updateTeacher(Long teacherId, UpdateTeacherRequest updateTeacherRequest) {
        Teacher teacher = getTeacher(teacherId);
        Profile profile = teacher.getProfile();

        if (updateTeacherRequest.firstName() != null) {
            profile.setFirstName(updateTeacherRequest.firstName());
        }
        if (updateTeacherRequest.lastName() != null) {
            profile.setLastName(updateTeacherRequest.lastName());
        }
        if (updateTeacherRequest.emailAddress() != null
                && !updateTeacherRequest.emailAddress().equalsIgnoreCase(profile.getEmailAddress())) {
            profileService.checkIfEmailAddressAlreadyExists(updateTeacherRequest.emailAddress());
            profile.setEmailAddress(updateTeacherRequest.emailAddress());
        }
        if (updateTeacherRequest.contactNumber() != null) {
            profile.setContactNumber(updateTeacherRequest.contactNumber());
        }
        if (updateTeacherRequest.title() != null) {
            teacher.setTitle(updateTeacherRequest.title());
        }
        if (updateTeacherRequest.gender() != null) {
            teacher.setGender(updateTeacherRequest.gender());
        }
        if (updateTeacherRequest.dateOfBirth() != null) {
            teacher.setDateOfBirth(updateTeacherRequest.dateOfBirth());
        }
        if (updateTeacherRequest.employeeNumber() != null) {
            teacher.setEmployeeNumber(updateTeacherRequest.employeeNumber());
        }
        if (updateTeacherRequest.employmentDate() != null) {
            teacher.setEmploymentDate(updateTeacherRequest.employmentDate());
        }
        if (updateTeacherRequest.address() != null) {
            teacher.setAddress(updateTeacherRequest.address());
        }
        if (updateTeacherRequest.photo() != null) {
            teacher.setPhoto(updateTeacherRequest.photo());
        }
        if (updateTeacherRequest.qualifications() != null) {
            replaceQualifications(teacher, updateTeacherRequest.qualifications());
        }
        if (updateTeacherRequest.specialities() != null) {
            replaceSpecialities(teacher, updateTeacherRequest.specialities(), teacher.getProfile().getAccount().getId());
        }

        return TeacherMapper.toDetailResponse(teacherRepository.save(teacher));
    }

    /** Updates only personal details; education and speciality are left untouched. */
    @Override
    @Transactional
    public TeacherDetailResponse updatePersonalDetails(Long teacherId, UpdatePersonalDetailsRequest request) {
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

        return TeacherMapper.toDetailResponse(teacherRepository.save(teacher));
    }

    @Override
    @Transactional(readOnly = true)
    public List<TeacherClassAssignmentResponse> getClassAssignments(Long teacherId) {
        return getTeacher(teacherId).getClassAssignments().stream()
                .map(TeacherMapper::toClassAssignmentResponse)
                .toList();
    }

    @Override
    @Transactional
    public List<TeacherClassAssignmentResponse> replaceClassAssignments(Long teacherId,
                                                                       List<TeacherClassAssignmentRequest> requests) {
        Teacher teacher = getTeacher(teacherId);
        Long accountId = teacher.getProfile().getAccount().getId();

        teacher.getClassAssignments().clear();
        teacherRepository.flush();

        for (TeacherClassAssignmentRequest request : requests) {
            Group group = groupRepository.findByIdAndGradeAccountId(request.classId(), accountId)
                    .orElseThrow(() -> new ApiException("Class with id " + request.classId() + " not found", HttpStatus.NOT_FOUND));
            Subject subject = subjectRepository.findByIdAndAccountId(request.subjectId(), accountId)
                    .orElseThrow(() -> new ApiException("Subject with id " + request.subjectId() + " not found", HttpStatus.NOT_FOUND));

            TeacherClassAssignment assignment = new TeacherClassAssignment();
            assignment.setTeacher(teacher);
            assignment.setGroup(group);
            assignment.setSubject(subject);
            teacher.getClassAssignments().add(assignment);
        }

        return teacherRepository.save(teacher).getClassAssignments().stream()
                .map(TeacherMapper::toClassAssignmentResponse)
                .toList();
    }

    private void replaceQualifications(Teacher teacher, List<TeacherQualificationDto> dtos) {
        teacher.getQualifications().clear();
        teacherRepository.flush();
        for (TeacherQualificationDto dto : dtos) {
            TeacherQualification qualification = new TeacherQualification();
            qualification.setTeacher(teacher);
            qualification.setQualification(dto.qualification());
            qualification.setInstitution(dto.institution());
            qualification.setFieldOfStudy(dto.fieldOfStudy());
            qualification.setYearCompleted(dto.yearCompleted());
            teacher.getQualifications().add(qualification);
        }
    }

    private void replaceSpecialities(Teacher teacher, List<TeacherSpecialityDto> dtos, Long accountId) {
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