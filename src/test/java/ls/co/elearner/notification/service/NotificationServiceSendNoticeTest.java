package ls.co.elearner.notification.service;

import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.grade.entity.Group;
import ls.co.elearner.grade.repository.GroupRepository;
import ls.co.elearner.learner.entity.Learner;
import ls.co.elearner.learner.repository.LearnerRepository;
import ls.co.elearner.notification.dto.NoticeRequest;
import ls.co.elearner.notification.entity.Notification;
import ls.co.elearner.notification.repository.NotificationRepository;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.profile.enums.Role;
import ls.co.elearner.profile.repository.ProfileRepository;
import ls.co.elearner.teacher.entity.Teacher;
import ls.co.elearner.teacher.repository.TeacherRepository;
import ls.co.elearner.timetable.entity.TimetableEntry;
import ls.co.elearner.timetable.repository.TimetableEntryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceSendNoticeTest {

    private static final Long ACCOUNT_ID = 10L;
    private static final Long TEACHER_PROFILE_ID = 1L;
    private static final Long ADMIN_PROFILE_ID = 2L;
    private static final Long CLASS_ID = 100L;
    private static final Long OTHER_CLASS_ID = 200L;

    @Mock
    private NotificationRepository notificationRepository;
    @Mock
    private ProfileRepository profileRepository;
    @Mock
    private TimetableEntryRepository timetableEntryRepository;
    @Mock
    private TeacherRepository teacherRepository;
    @Mock
    private GroupRepository groupRepository;
    @Mock
    private LearnerRepository learnerRepository;

    @InjectMocks
    private NotificationService service;

    @Test
    void teacherSendsToClassTheyTeach() {
        Profile sender = profile(TEACHER_PROFILE_ID);
        Group group = group(CLASS_ID);
        stubSender(sender);
        when(groupRepository.findByIdAndGradeAccountId(CLASS_ID, ACCOUNT_ID)).thenReturn(Optional.of(group));
        when(timetableEntryRepository.findByGroupIdOrderByPeriodStartTimeAsc(CLASS_ID))
                .thenReturn(List.of(entry(group, profile(TEACHER_PROFILE_ID)), entry(group, profile(5L))));
        when(notificationRepository.nextClassNoticeReference()).thenReturn(77L);
        when(profileRepository.findAllById(any())).thenReturn(List.of(profile(TEACHER_PROFILE_ID), profile(5L)));

        service.sendNotice(teacher(), new NoticeRequest(NoticeRequest.Audience.CLASS, CLASS_ID, "Title", "Body"));

        List<Notification> saved = capturedSaved();
        assertEquals(2, saved.size());
        assertTrue(saved.stream().allMatch(n -> n.getScope() == Notification.Scope.CLASS));
        assertTrue(saved.stream().allMatch(n -> n.getReferenceId() == 77L));
        assertTrue(saved.stream().allMatch(n -> group.equals(n.getGroup())));
    }

    @Test
    void classNoticeReachesLearnersInGroup() {
        Profile sender = profile(TEACHER_PROFILE_ID);
        Group group = group(CLASS_ID);
        Profile learnerProfile = profile(9L);
        Learner learner = new Learner();
        learner.setProfile(learnerProfile);
        learner.setGroup(group);
        stubSender(sender);
        when(groupRepository.findByIdAndGradeAccountId(CLASS_ID, ACCOUNT_ID)).thenReturn(Optional.of(group));
        when(timetableEntryRepository.findByGroupIdOrderByPeriodStartTimeAsc(CLASS_ID))
                .thenReturn(List.of(entry(group, profile(TEACHER_PROFILE_ID))));
        when(learnerRepository.findByGroupIdOrderByProfileFirstNameAscProfileLastNameAsc(CLASS_ID))
                .thenReturn(List.of(learner));
        when(notificationRepository.nextClassNoticeReference()).thenReturn(78L);
        when(profileRepository.findAllById(any())).thenReturn(List.of(profile(TEACHER_PROFILE_ID), learnerProfile));

        service.sendNotice(teacher(), new NoticeRequest(NoticeRequest.Audience.CLASS, CLASS_ID, "Title", "Body"));

        List<Notification> saved = capturedSaved();
        assertEquals(2, saved.size());
        assertTrue(saved.stream().anyMatch(n -> n.getRecipient().getId().equals(9L)));
    }

    @Test
    void teacherCannotSendToClassTheyDoNotTeach() {
        Group group = group(OTHER_CLASS_ID);
        stubSender(profile(TEACHER_PROFILE_ID));
        when(groupRepository.findByIdAndGradeAccountId(OTHER_CLASS_ID, ACCOUNT_ID)).thenReturn(Optional.of(group));
        when(timetableEntryRepository.findByGroupIdOrderByPeriodStartTimeAsc(OTHER_CLASS_ID))
                .thenReturn(List.of(entry(group, profile(99L))));

        NoticeRequest request = new NoticeRequest(NoticeRequest.Audience.CLASS, OTHER_CLASS_ID, "Title", "Body");
        AuthenticatedUser caller = teacher();
        ApiException ex = assertThrows(ApiException.class, () -> service.sendNotice(caller, request));

        assertEquals(HttpStatus.FORBIDDEN, ex.getHttpStatus());
        verify(notificationRepository, never()).saveAll(anyList());
    }

    @Test
    void classNoticeRequiresClassId() {
        AuthenticatedUser caller = teacher();
        stubSender(profile(TEACHER_PROFILE_ID));
        NoticeRequest request = new NoticeRequest(NoticeRequest.Audience.CLASS, null, "Title", "Body");

        ApiException ex = assertThrows(ApiException.class, () -> service.sendNotice(caller, request));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getHttpStatus());
        verify(notificationRepository, never()).saveAll(anyList());
    }

    @Test
    void classNotFoundReturns404() {
        AuthenticatedUser caller = teacher();
        stubSender(profile(TEACHER_PROFILE_ID));
        when(groupRepository.findByIdAndGradeAccountId(CLASS_ID, ACCOUNT_ID)).thenReturn(Optional.empty());
        NoticeRequest request = new NoticeRequest(NoticeRequest.Audience.CLASS, CLASS_ID, "Title", "Body");

        ApiException ex = assertThrows(ApiException.class, () -> service.sendNotice(caller, request));

        assertEquals(HttpStatus.NOT_FOUND, ex.getHttpStatus());
    }

    @Test
    void teacherCannotSendSchoolWideNotice() {
        AuthenticatedUser caller = teacher();
        NoticeRequest request = new NoticeRequest(NoticeRequest.Audience.SCHOOL, null, "Title", "Body");

        ApiException ex = assertThrows(ApiException.class, () -> service.sendNotice(caller, request));

        assertEquals(HttpStatus.FORBIDDEN, ex.getHttpStatus());
        verify(notificationRepository, never()).saveAll(anyList());
    }

    @Test
    void teacherSendsToOtherTeachers() {
        Teacher colleague = teacher(profile(3L));
        stubSender(profile(TEACHER_PROFILE_ID));
        when(teacherRepository.findByProfileAccountId(any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(colleague)));
        when(profileRepository.findAllById(any())).thenReturn(List.of(profile(3L)));

        service.sendNotice(teacher(), new NoticeRequest(NoticeRequest.Audience.TEACHERS, null, "Title", "Body"));

        List<Notification> saved = capturedSaved();
        assertEquals(1, saved.size());
        assertEquals(Notification.Scope.TEACHERS, saved.get(0).getScope());
    }

    @Test
    void adminSendsSchoolWideNotice() {
        AuthenticatedUser caller = admin();
        stubSender(profile(ADMIN_PROFILE_ID));
        when(teacherRepository.findByProfileAccountId(any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(teacher(profile(3L)), teacher(profile(4L)))));
        when(profileRepository.findAllById(any())).thenReturn(List.of(profile(3L), profile(4L)));

        service.sendNotice(caller, new NoticeRequest(NoticeRequest.Audience.SCHOOL, null, "Title", "Body"));

        List<Notification> saved = capturedSaved();
        assertEquals(2, saved.size());
        assertTrue(saved.stream().allMatch(n -> n.getScope() == Notification.Scope.SCHOOL));
    }

    @Test
    void adminSendsToAnyClassWithoutTeachingIt() {
        AuthenticatedUser caller = admin();
        Group group = group(CLASS_ID);
        stubSender(profile(ADMIN_PROFILE_ID));
        when(groupRepository.findByIdAndGradeAccountId(CLASS_ID, ACCOUNT_ID)).thenReturn(Optional.of(group));
        when(timetableEntryRepository.findByGroupIdOrderByPeriodStartTimeAsc(CLASS_ID))
                .thenReturn(List.of(entry(group, profile(5L))));
        when(notificationRepository.nextClassNoticeReference()).thenReturn(78L);
        when(profileRepository.findAllById(any())).thenReturn(List.of(profile(5L)));

        service.sendNotice(caller, new NoticeRequest(NoticeRequest.Audience.CLASS, CLASS_ID, "Title", "Body"));

        List<Notification> saved = capturedSaved();
        assertEquals(1, saved.size());
        assertEquals(Notification.Scope.CLASS, saved.get(0).getScope());
    }

    @Test
    void trimsTitleAndBeforeSaving() {
        AuthenticatedUser caller = admin();
        stubSender(profile(ADMIN_PROFILE_ID));
        when(teacherRepository.findByProfileAccountId(any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(teacher(profile(3L)))));
        when(profileRepository.findAllById(any())).thenReturn(List.of(profile(3L)));

        service.sendNotice(caller, new NoticeRequest(NoticeRequest.Audience.SCHOOL, null, "  Hi  ", "  Body  "));

        Notification saved = capturedSaved().get(0);
        assertEquals("Hi", saved.getTitle());
        assertEquals("Body", saved.getBody());
    }

    @Test
    void rejectsCallerWithoutAccount() {
        AuthenticatedUser caller = new AuthenticatedUser(ADMIN_PROFILE_ID, null, "root@example.com", Role.SUPER_ADMIN);
        NoticeRequest request = new NoticeRequest(NoticeRequest.Audience.SCHOOL, null, "Title", "Body");

        ApiException ex = assertThrows(ApiException.class, () -> service.sendNotice(caller, request));

        assertEquals(HttpStatus.FORBIDDEN, ex.getHttpStatus());
        verify(notificationRepository, never()).saveAll(anyList());
    }

    private void stubSender(Profile sender) {
        when(profileRepository.findById(sender.getId())).thenReturn(Optional.of(sender));
    }

    @SuppressWarnings("unchecked")
    private List<Notification> capturedSaved() {
        ArgumentCaptor<List<Notification>> captor = ArgumentCaptor.forClass(List.class);
        verify(notificationRepository).saveAll(captor.capture());
        return captor.getValue();
    }

    private static AuthenticatedUser teacher() {
        return new AuthenticatedUser(TEACHER_PROFILE_ID, ACCOUNT_ID, "teacher@example.com", Role.TEACHER);
    }

    private static AuthenticatedUser admin() {
        return new AuthenticatedUser(ADMIN_PROFILE_ID, ACCOUNT_ID, "admin@example.com", Role.ADMIN);
    }

    private static Profile profile(Long id) {
        Profile profile = new Profile();
        profile.setId(id);
        return profile;
    }

    private static Teacher teacher(Profile profile) {
        Teacher teacher = new Teacher();
        teacher.setProfile(profile);
        return teacher;
    }

    private static Group group(Long id) {
        Group group = new Group();
        group.setId(id);
        return group;
    }

    private static TimetableEntry entry(Group group, Profile teacherProfile) {
        TimetableEntry entry = new TimetableEntry();
        entry.setGroup(group);
        entry.setTeacher(teacher(teacherProfile));
        return entry;
    }
}
