package ls.co.elearner.classnote.service;

import ls.co.elearner.auth.security.AuthenticatedUser;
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
import ls.co.elearner.subject.repository.SubjectRepository;
import ls.co.elearner.teacher.service.TeacherService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClassNoteServiceTest {

    private static final long TEACHER_ID = 18L;
    private static final long OTHER_TEACHER_ID = 99L;
    private static final long GROUP_ID = 4L;
    private static final long SUBJECT_ID = 7L;

    @Mock
    private ClassNoteRepository noteRepository;

    @Mock
    private TeacherService teacherService;

    @Mock
    private ProfileRepository profileRepository;

    @Mock
    private SubjectRepository subjectRepository;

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
        NoteAttachmentDto link = new NoteAttachmentDto("link", " ", null, null, null, null);
        CreateClassNoteRequest request = request("Title", "Body", null, link, false);

        ApiException ex = assertThrows(ApiException.class,
                () -> service.create(TEACHER_ID, teacher, request));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getHttpStatus());
        verify(noteRepository, never()).save(any());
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
        Group group = new Group();
        group.setId(GROUP_ID);
        Subject subject = new Subject();
        subject.setId(SUBJECT_ID);
        subject.setName("Life Orientation");
        Profile author = profile(TEACHER_ID);
        when(teacherService.requireTaughtGroup(TEACHER_ID, teacher, GROUP_ID, SUBJECT_ID)).thenReturn(group);
        when(subjectRepository.findById(SUBJECT_ID)).thenReturn(Optional.of(subject));
        when(profileRepository.findById(TEACHER_ID)).thenReturn(Optional.of(author));
    }

    private ClassNote noteAuthoredBy(long authorId, String indexStatus, Instant indexStartedAt) {
        Group group = new Group();
        group.setId(GROUP_ID);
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
        profile.setFirstName("Nana");
        profile.setLastName("Teacher");
        return profile;
    }

    private static CreateClassNoteRequest request(String title, String body, String topic,
                                                  NoteAttachmentDto attachment, boolean indexing) {
        return new CreateClassNoteRequest(GROUP_ID, SUBJECT_ID, topic, title, body, attachment, indexing);
    }
}
