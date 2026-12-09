package ls.co.elearner.teacher.service;

import ls.co.elearner.account.entity.Account;
import ls.co.elearner.account.service.AccountService;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.profile.mapper.ProfileMapper;
import ls.co.elearner.profile.service.ProfileService;
import ls.co.elearner.teacher.dto.CreateTeacherRequest;
import ls.co.elearner.teacher.dto.UpdateTeacherRequest;
import ls.co.elearner.teacher.entity.Teacher;
import ls.co.elearner.teacher.repository.TeacherRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TeacherServiceImpl implements TeacherService {

    private final TeacherRepository teacherRepository;
    private final ProfileService profileService;
    private final AccountService accountService;

    public TeacherServiceImpl(TeacherRepository teacherRepository,
                              ProfileService profileService,
                              AccountService accountService) {
        this.teacherRepository = teacherRepository;
        this.profileService = profileService;
        this.accountService = accountService;
    }

    @Override
    @Transactional
    public void addTeacher(CreateTeacherRequest createTeacherRequest) {
        Account account = accountService.getAccount(createTeacherRequest.accountId());

        String normalisedEmailAddress = createTeacherRequest.emailAddress().toLowerCase();
        if (profileService.isEmailAddressInUse(normalisedEmailAddress)) {
            throw new ApiException("Email address is already in use", HttpStatus.CONFLICT);
        }

        Profile profile = ProfileMapper.toProfile(createTeacherRequest, account);
        Teacher teacher = new Teacher();
        teacher.setProfile(profile);
        teacherRepository.save(teacher);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Teacher> listTeachers(Long accountId, Pageable pageable) {
        return teacherRepository.findByProfileAccountId(accountId, pageable);
    }

    @Override
    @Transactional
    public void updateTeacher(Long teacherId, UpdateTeacherRequest updateTeacherRequest) {
        Teacher teacher = getTeacher(teacherId);
        Profile profile = teacher.getProfile();

        if (updateTeacherRequest.firstName() != null) {
            profile.setFirstName(updateTeacherRequest.firstName());
        }
        if (updateTeacherRequest.lastName() != null) {
            profile.setLastName(updateTeacherRequest.lastName());
        }
        if (updateTeacherRequest.contactNumber() != null) {
            profile.setContactNumber(updateTeacherRequest.contactNumber());
        }

        teacherRepository.save(teacher);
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