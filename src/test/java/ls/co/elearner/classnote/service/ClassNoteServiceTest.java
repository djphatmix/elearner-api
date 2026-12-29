package ls.co.elearner.classnote.service;

import ls.co.elearner.account.entity.Account;
import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.grade.entity.Grade;
import ls.co.elearner.classnote.dto.ClassNoteResponse;
import ls.co.elearner.classnote.dto.CreateClassNoteRequest;
import ls.co.elearner.classnote.dto.NoteAttachmentDto;
import ls.co.elearner.classnote.dto.UpdateNoteIndexStatusRequest;
import ls.co.elearner.classnote.entity.ClassNote;
import ls.co.elearner.classnote.repository.ClassNoteRepository;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.grade.entity.Group;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.profile.enums.Role;
import ls.co.elearner.profile.repository.ProfileRepository;
import ls.co.elearner.subject.entity.Subject;
import ls.co.elearner.storage.AwsS3Service;
import ls.co.elearner.subject.repository.SubjectRepository;
import ls.co.elearner.teacher.service.TeacherService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClassNoteServiceTest {

    private static final long TEACHER_ID = 18L;
    private static final long OTHER_TEACHER_ID = 99L;
    private static final long GROUP_ID = 4L;
    private static final long SUBJECT_ID = 7L;
    private static final long NOTE_ID = 1L;

    @Mock
    private ClassNoteRepository noteRepository;

    @Mock
    private TeacherService teacherService;

    @Mock
    private ProfileRepository profileRepository;

    @Mock
    private SubjectRepository subjectRepository;

    @Mock
    private AwsS3Service s3Service;

    @InjectMocks
    private ClassNoteService service;

    private final AuthenticatedUser teacher = new AuthenticatedUser(TEACHER_ID, 1L, "t@school.test", Role.TEACHER);

    @Test
    void createRejectsBlankTitleWithoutSaving() {
        CreateClassNoteRequest request = request("   ", "Some body", null, null, false);

        ApiException ex = assertThrows(ApiException.class,
                () -> service.create(TEACHER_ID, teacher, request));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getHttpStatus());
        verify(noteRepository, never()).save(any());
    }

    @Test
    void createRejectsNoteWithNeitherBodyNorAttachment() {
        CreateClassNoteRequest request = request("Title", "  ", null, null, false);

        ApiException ex = assertThrows(ApiException.class,
                () -> service.create(TEACHER_ID, teacher, request));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getHttpStatus());
        verify(noteRepository, never()).save(any());
    }

    @Test
    void createRejectsLinkAttachmentWithoutUrl() {
        NoteAttachmentDto link = new NoteAttachmentDto("link", " ", null, null, null, null, null);
        CreateClassNoteRequest request = request("Title", "Body", null, link, false);

        ApiException ex = assertThrows(ApiException.class,
                () -> service.create(TEACHER_ID, teacher, request));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getHttpStatus());
        verify(noteRepository, never()).save(any());
    }

    @Test
    void createStoresUploadedS3KeyWithoutFileContent() {
        stubLookups();
        when(noteRepository.save(any(ClassNote.class))).thenAnswer(inv -> inv.getArgument(0));
        when(s3Service.presignedGetUrl(anyString())).thenReturn("https://s3.example/presigned");
        String key = "sch123/life-orientation/grade-10/class-a/abc-worksheet.pdf";
        NoteAttachmentDto file = new NoteAttachmentDto("file", null, "Worksheet 1.pdf", "application/pdf", 3L,
                key, null);

        ClassNoteResponse response = service.create(TEACHER_ID, teacher, request("Title", "Body", "Topic", file, false));

        verify(s3Service, never()).presignedPutUrl(anyString(), anyString());
        ArgumentCaptor<ClassNote> saved = ArgumentCaptor.forClass(ClassNote.class);
        verify(noteRepository).save(saved.capture());
        assertEquals(key, saved.getValue().getAttachmentKey());
        assertNull(saved.getValue().getAttachmentData());
        assertEquals("https://s3.example/presigned", response.attachment().dataUrl());
    }

    @Test
    void createRejectsFileWithoutS3Key() {
        NoteAttachmentDto file = new NoteAttachmentDto("file", null, "Worksheet.pdf", "application/pdf", 3L,
                null, "data:application/pdf;base64,AQID");
        CreateClassNoteRequest request = request("Title", "Body", null, file, false);

        ApiException ex = assertThrows(ApiException.class,
                () -> service.create(TEACHER_ID, teacher, request));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getHttpStatus());
        verify(noteRepository, never()).save(any());
    }

    @Test
    void createRejectsKeyOutsideTeacherClassFolder() {
        stubLookups();
        NoteAttachmentDto file = new NoteAttachmentDto("file", null, "Worksheet.pdf", "application/pdf", 3L,
                "other-school/maths/grade-1/class-z/abc-worksheet.pdf", null);
        CreateClassNoteRequest request = request("Title", "Body", null, file, false);

        ApiException ex = assertThrows(ApiException.class,
                () -> service.create(TEACHER_ID, teacher, request));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getHttpStatus());
        verify(noteRepository, never()).save(any());
    }

    @Test
    void legacyDataUrlAttachmentIsReturnedAsIsWithoutS3() {
        ClassNote note = noteAuthoredBy(TEACHER_ID, null, null);
        note.setId(NOTE_ID);
        note.setAttachmentKind("file");
        note.setAttachmentName("old.txt");
        note.setAttachmentData("data:text/plain;base64,aGk=");
        when(noteRepository.findByGroupIdOrderByCreatedAtDesc(GROUP_ID))
                .thenReturn(List.of(note));

        ClassNoteResponse response = service.list(TEACHER_ID, teacher, GROUP_ID).stream()
                .filter(r -> r.id().equals(NOTE_ID)).findFirst().orElseThrow();

        assertEquals("data:text/plain;base64,aGk=", response.attachment().dataUrl());
        verify(s3Service, never()).presignedGetUrl(anyString());
    }

    @Test
    void updateKeepsExistingS3KeyWithoutReuploading() {
        ClassNote note = noteAuthoredBy(TEACHER_ID, null, null);
        note.setAttachmentKind("file");
        note.setAttachmentName("old.txt");
        note.setAttachmentKey("sch123/life-orientation/grade-10/class-a/abc-old.txt");
        when(noteRepository.findById(NOTE_ID)).thenReturn(Optional.of(note));
        when(teacherService.requireTaughtGroup(TEACHER_ID, teacher, GROUP_ID, SUBJECT_ID)).thenReturn(note.getGroup());
        Subject subject = new Subject();
        subject.setId(SUBJECT_ID);
        subject.setName("Life Orientation");
        when(subjectRepository.findById(SUBJECT_ID)).thenReturn(Optional.of(subject));
        when(noteRepository.save(any(ClassNote.class))).thenAnswer(inv -> inv.getArgument(0));
        when(s3Service.presignedGetUrl(anyString())).thenReturn("https://s3.example/presigned");
        NoteAttachmentDto kept = new NoteAttachmentDto("file", null, "old.txt", "text/plain", 2L,
                "sch123/life-orientation/grade-10/class-a/abc-old.txt", null);

        service.update(TEACHER_ID, teacher, NOTE_ID, request("Title", "Body", "Topic", kept, false));

        verify(s3Service, never()).presignedPutUrl(anyString(), anyString());
        assertEquals("sch123/life-orientation/grade-10/class-a/abc-old.txt", note.getAttachmentKey());
    }

    @Test
    void createSavesNoteAndMarksIndexingPending() {
        stubLookups();
        when(noteRepository.save(any(ClassNote.class))).thenAnswer(inv -> inv.getArgument(0));
        CreateClassNoteRequest request = request("  Photosynthesis  ", "  Chlorophyll notes  ", "  Plants ", null, true);

        ClassNoteResponse response = service.create(TEACHER_ID, teacher, request);

        assertEquals("Photosynthesis", response.title());
        assertEquals("Chlorophyll notes", response.body());
        assertEquals("Plants", response.topic());
        assertEquals("PENDING", response.indexStatus());
        assertTrue(response.mine());
    }

    @Test
    void createTreatsBlankTopicAsNoTopic() {
        stubLookups();
        when(noteRepository.save(any(ClassNote.class))).thenAnswer(inv -> inv.getArgument(0));

        ClassNoteResponse response = service.create(TEACHER_ID, teacher,
                request("Title", "Body", "   ", null, false));

        assertNull(response.topic());
        assertNull(response.indexStatus());
    }

    @Test
    void deleteByNonAuthorIsForbiddenAndDoesNotDelete() {
        ClassNote note = noteAuthoredBy(OTHER_TEACHER_ID, null, null);
        when(noteRepository.findById(1L)).thenReturn(Optional.of(note));

        ApiException ex = assertThrows(ApiException.class,
                () -> service.delete(TEACHER_ID, teacher, 1L));

        assertEquals(HttpStatus.FORBIDDEN, ex.getHttpStatus());
        verify(noteRepository, never()).delete(any());
    }

    @Test
    void deleteByAuthorRemovesNote() {
        ClassNote note = noteAuthoredBy(TEACHER_ID, null, null);
        when(noteRepository.findById(1L)).thenReturn(Optional.of(note));

        service.delete(TEACHER_ID, teacher, 1L);

        verify(noteRepository).delete(note);
    }

    @Test
    void pendingIndexingOlderThanElevenMinutesReportsFailed() {
        ClassNote note = noteAuthoredBy(TEACHER_ID, "PENDING", Instant.now().minusSeconds(20 * 60));
        when(noteRepository.findByGroupIdOrderByCreatedAtDesc(GROUP_ID)).thenReturn(List.of(note));

        List<ClassNoteResponse> notes = service.list(TEACHER_ID, teacher, GROUP_ID);

        assertEquals("FAILED", notes.get(0).indexStatus());
        assertEquals("Indexing did not finish. Try again.", notes.get(0).indexMessage());
    }

    @Test
    void recentPendingIndexingStaysPending() {
        ClassNote note = noteAuthoredBy(TEACHER_ID, "PENDING", Instant.now().minusSeconds(60));
        when(noteRepository.findByGroupIdOrderByCreatedAtDesc(GROUP_ID)).thenReturn(List.of(note));

        List<ClassNoteResponse> notes = service.list(TEACHER_ID, teacher, GROUP_ID);

        assertEquals("PENDING", notes.get(0).indexStatus());
    }

    @Test
    void updateIndexStatusRejectsUnknownStatus() {
        ClassNote note = noteAuthoredBy(TEACHER_ID, "PENDING", Instant.now());
        when(noteRepository.findById(1L)).thenReturn(Optional.of(note));

        ApiException ex = assertThrows(ApiException.class,
                () -> service.updateIndexStatus(TEACHER_ID, teacher, 1L,
                        new UpdateNoteIndexStatusRequest("BOGUS", null)));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getHttpStatus());
        verify(noteRepository, never()).save(any());
    }

    private void stubLookups() {
        Group group = classGroup();
        Subject subject = new Subject();
        subject.setId(SUBJECT_ID);
        subject.setName("Life Orientation");
        Profile author = profile(TEACHER_ID);
        when(teacherService.requireTaughtGroup(TEACHER_ID, teacher, GROUP_ID, SUBJECT_ID)).thenReturn(group);
        when(subjectRepository.findById(SUBJECT_ID)).thenReturn(Optional.of(subject));
        when(profileRepository.findById(TEACHER_ID)).thenReturn(Optional.of(author));
    }

    private static Group classGroup() {
        Account account = new Account();
        account.setSchoolCode("SCH123");
        Grade grade = new Grade();
        grade.setName("Grade 10");
        grade.setAccount(account);
        Group group = new Group();
        group.setId(GROUP_ID);
        group.setName("Class A");
        group.setGrade(grade);
        return group;
    }

    private ClassNote noteAuthoredBy(long authorId, String indexStatus, Instant indexStartedAt) {
        Group group = classGroup();
        Subject subject = new Subject();
        subject.setId(SUBJECT_ID);
        subject.setName("Life Orientation");
        ClassNote note = new ClassNote();
        note.setGroup(group);
        note.setSubject(subject);
        note.setAuthor(profile(authorId));
        note.setTitle("Title");
        note.setBody("Body");
        note.setIndexStatus(indexStatus);
        note.setIndexStartedAt(indexStartedAt);
        note.setCreatedAt(Instant.now());
        return note;
    }

    private static Profile profile(long id) {
        Profile profile = new Profile();
        profile.setId(id);
        Account account = new Account();
        account.setSchoolCode("SCH123");
        profile.setAccount(account);
        profile.setFirstName("Nana");
        profile.setLastName("Teacher");
        return profile;
    }

    private static CreateClassNoteRequest request(String title, String body, String topic,
                                                  NoteAttachmentDto attachment, boolean indexing) {
        return new CreateClassNoteRequest(GROUP_ID, SUBJECT_ID, topic, title, body, attachment, indexing);
    }
}
