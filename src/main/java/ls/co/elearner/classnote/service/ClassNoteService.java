package ls.co.elearner.classnote.service;

import ls.co.elearner.account.entity.Account;
import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.classnote.dto.ClassNoteResponse;
import ls.co.elearner.classnote.dto.CreateClassNoteRequest;
import ls.co.elearner.classnote.dto.NoteAttachmentDto;
import ls.co.elearner.classnote.dto.NoteSubjectResponse;
import ls.co.elearner.classnote.dto.UpdateNoteIndexStatusRequest;
import ls.co.elearner.classnote.dto.UploadUrlRequest;
import ls.co.elearner.classnote.dto.UploadUrlResponse;
import ls.co.elearner.classnote.entity.ClassNote;
import ls.co.elearner.classnote.repository.ClassNoteRepository;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.grade.entity.Group;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.profile.repository.ProfileRepository;
import ls.co.elearner.storage.AwsS3Service;
import ls.co.elearner.subject.entity.Subject;
import ls.co.elearner.subject.repository.SubjectRepository;
import ls.co.elearner.teacher.service.TeacherService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class ClassNoteService {

    private static final int MAX_TITLE = 120;
    private static final int MAX_TOPIC = 80;
    private static final int MAX_BODY = 5000;
    private static final Duration INDEX_STUCK_AFTER = Duration.ofMinutes(11);
    private static final String INDEX_STUCK_MESSAGE = "Indexing did not finish. Try again.";
    private static final Set<String> INDEX_STATUSES = Set.of("PENDING", "DONE", "FAILED");

    private final ClassNoteRepository noteRepository;
    private final TeacherService teacherService;
    private final ProfileRepository profileRepository;
    private final SubjectRepository subjectRepository;
    private final AwsS3Service s3Service;

    public ClassNoteService(ClassNoteRepository noteRepository,
                            TeacherService teacherService,
                            ProfileRepository profileRepository,
                            SubjectRepository subjectRepository,
                            AwsS3Service s3Service) {
        this.noteRepository = noteRepository;
        this.teacherService = teacherService;
        this.profileRepository = profileRepository;
        this.subjectRepository = subjectRepository;
        this.s3Service = s3Service;
    }

    @Transactional(readOnly = true)
    public List<ClassNoteResponse> list(Long profileId, AuthenticatedUser caller, Long groupId) {
        requireClassAccess(profileId, caller, groupId);
        return noteRepository.findByGroupIdOrderByCreatedAtDesc(groupId).stream()
                .map(note -> toResponse(note, profileId))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<NoteSubjectResponse> subjects(Long profileId, AuthenticatedUser caller, Long groupId) {
        List<Subject> taught = teacherService.getTaughtSubjects(profileId, caller, groupId);
        List<Subject> source = taught.isEmpty()
                ? subjectRepository.findByAccountIdOrderByCodeAsc(caller.accountId())
                : taught;
        return source.stream().map(s -> new NoteSubjectResponse(s.getId(), s.getName())).toList();
    }

    @Transactional
    public ClassNoteResponse create(Long profileId, AuthenticatedUser caller, CreateClassNoteRequest request) {
        validate(request);
        Group group = teacherService.requireTaughtGroup(profileId, caller, request.groupId(), request.subjectId());
        Subject subject = subjectRepository.findById(request.subjectId())
                .orElseThrow(() -> new ApiException("Subject not found", HttpStatus.NOT_FOUND));
        Profile author = profileRepository.findById(profileId)
                .orElseThrow(() -> new ApiException("Teacher not found", HttpStatus.NOT_FOUND));

        ClassNote note = new ClassNote();
        note.setGroup(group);
        note.setAuthor(author);
        applyContent(note, subject, request);
        if (Boolean.TRUE.equals(request.indexing())) {
            note.setIndexStatus("PENDING");
            note.setIndexStartedAt(Instant.now());
        }
        return toResponse(noteRepository.save(note), profileId);
    }

    /** Edits the author's note. The class stays the same; the subject, topic, title, body and attachment may change. */
    @Transactional
    public ClassNoteResponse update(Long profileId, AuthenticatedUser caller, Long noteId, CreateClassNoteRequest request) {
        ClassNote note = requireOwnNote(profileId, caller, noteId);
        validate(request);
        if (!note.getGroup().getId().equals(request.groupId())) {
            throw bad("A note cannot be moved to another class.");
        }
        Subject subject = subjectRepository.findById(request.subjectId())
                .orElseThrow(() -> new ApiException("Subject not found", HttpStatus.NOT_FOUND));
        teacherService.requireTaughtGroup(profileId, caller, request.groupId(), request.subjectId());
        applyContent(note, subject, request);
        return toResponse(noteRepository.save(note), profileId);
    }

    @Transactional
    public void delete(Long profileId, AuthenticatedUser caller, Long noteId) {
        ClassNote note = requireOwnNote(profileId, caller, noteId);
        String attachmentKey = note.getAttachmentKey();
        noteRepository.delete(note);
        if (attachmentKey != null) {
            s3Service.deleteObject(attachmentKey);
        }
    }

    @Transactional
    public ClassNoteResponse updateIndexStatus(Long profileId, AuthenticatedUser caller, Long noteId,
                                               UpdateNoteIndexStatusRequest request) {
        ClassNote note = requireOwnNote(profileId, caller, noteId);
        String status = request.status() == null ? "" : request.status().toUpperCase(Locale.ROOT);
        if (!INDEX_STATUSES.contains(status)) {
            throw bad("Index status must be PENDING, DONE or FAILED.");
        }
        note.setIndexStatus(status);
        note.setIndexMessage(request.message() == null || request.message().isBlank() ? null : request.message().trim());
        note.setIndexStartedAt(status.equals("PENDING") ? Instant.now() : null);
        return toResponse(noteRepository.save(note), profileId);
    }

    /**
     * The saved note an ingest request refers to, checked to be the caller's own note on a group and subject
     * they teach, with the attachment key it was saved with.
     */
    @Transactional(readOnly = true)
    public ClassNote requireIngestableNote(AuthenticatedUser caller, Long noteId, String attachmentKey) {
        if (caller == null || caller.profileId() == null) {
            throw new ApiException("Sign in to ingest notes", HttpStatus.UNAUTHORIZED);
        }
        ClassNote note = requireOwnNote(caller.profileId(), caller, noteId);
        String savedKey = note.getAttachmentKey();
        boolean hasAttachment = attachmentKey != null && !attachmentKey.isBlank();
        if (hasAttachment && !attachmentKey.equals(savedKey)) {
            throw new ApiException("The file does not belong to this note", HttpStatus.BAD_REQUEST);
        }
        return note;
    }

    private ClassNote requireOwnNote(Long profileId, AuthenticatedUser caller, Long noteId) {
        ClassNote note = noteRepository.findById(noteId)
                .orElseThrow(() -> new ApiException("Note not found", HttpStatus.NOT_FOUND));
        if (!note.getAuthor().getId().equals(profileId)) {
            throw new ApiException("Only the author can change this note", HttpStatus.FORBIDDEN);
        }
        teacherService.requireTaughtGroup(profileId, caller, note.getGroup().getId(), note.getSubject().getId());
        return note;
    }

    private void requireClassAccess(Long profileId, AuthenticatedUser caller, Long groupId) {
        teacherService.getTaughtSubjects(profileId, caller, groupId);
    }

    private void validateAttachment(NoteAttachmentDto attachment) {
        if (attachment == null) {
            return;
        }
        if ("link".equals(attachment.kind())) {
            if (attachment.url() == null || attachment.url().isBlank()) {
                throw bad("Attachment link is required.");
            }
            return;
        }
        if (!"file".equals(attachment.kind())) {
            throw bad("Attachment kind must be link or file.");
        }
        if (attachment.key() == null || attachment.key().isBlank()) {
            throw bad("Attachment file has not been uploaded.");
        }
    }

    private void validate(CreateClassNoteRequest request) {
        String title = trimmed(request.title());
        String body = trimmed(request.body());
        String topic = trimmed(request.topic());
        if (title.isEmpty() || title.length() > MAX_TITLE) {
            throw bad("Title is required and must be at most " + MAX_TITLE + " characters.");
        }
        if (body.length() > MAX_BODY) {
            throw bad("Note body must be at most " + MAX_BODY + " characters.");
        }
        if (topic != null && topic.length() > MAX_TOPIC) {
            throw bad("Topic must be at most " + MAX_TOPIC + " characters.");
        }
        if (body.isEmpty() && request.attachment() == null) {
            throw bad("Add a note body or an attachment.");
        }
        validateAttachment(request.attachment());
    }

    private void applyContent(ClassNote note, Subject subject, CreateClassNoteRequest request) {
        String topic = trimmed(request.topic());
        note.setSubject(subject);
        note.setTopic(topic == null || topic.isEmpty() ? null : topic);
        note.setTitle(trimmed(request.title()));
        note.setBody(trimmed(request.body()));
        applyAttachment(note, request.attachment());
    }

    private void applyAttachment(ClassNote note, NoteAttachmentDto attachment) {
        if (attachment == null) {
            return;
        }
        note.setAttachmentKind(attachment.kind());
        note.setAttachmentUrl(attachment.url());
        note.setAttachmentName(attachment.name());
        note.setAttachmentType(attachment.type());
        note.setAttachmentSize(attachment.size());
        if (!"file".equals(attachment.kind())) {
            note.setAttachmentData(null);
            note.setAttachmentKey(null);
            return;
        }
        String key = attachment.key();
        if (!key.equals(note.getAttachmentKey())) {
            String expectedPrefix = AwsS3Service.folderPrefix(
                    schoolCode(note),
                    note.getSubject().getName(),
                    note.getGroup().getGrade().getName(),
                    note.getGroup().getName());
            if (!key.startsWith(expectedPrefix)) {
                throw bad("Attachment key does not belong to this class.");
            }
        }
        note.setAttachmentKey(key);
        note.setAttachmentData(null);
    }

    private String schoolCode(ClassNote note) {
        Account account = note.getAuthor().getAccount();
        return account == null ? null : account.getSchoolCode();
    }

    /** Issues a presigned PUT URL for a file the browser will upload straight to S3. */
    @Transactional(readOnly = true)
    public UploadUrlResponse uploadUrl(Long profileId, AuthenticatedUser caller, UploadUrlRequest request) {
        if (request.groupId() == null || request.subjectId() == null
                || request.fileName() == null || request.fileName().isBlank()) {
            throw bad("Group, subject and file name are required.");
        }
        Group group = teacherService.requireTaughtGroup(profileId, caller, request.groupId(), request.subjectId());
        Subject subject = subjectRepository.findById(request.subjectId())
                .orElseThrow(() -> new ApiException("Subject not found", HttpStatus.NOT_FOUND));
        Profile author = profileRepository.findById(profileId)
                .orElseThrow(() -> new ApiException("Teacher not found", HttpStatus.NOT_FOUND));
        Account account = author.getAccount();
        String key = AwsS3Service.buildAttachmentKey(
                account == null ? null : account.getSchoolCode(),
                subject.getName(),
                group.getGrade().getName(),
                group.getName(),
                request.fileName());
        String contentType = request.contentType() == null || request.contentType().isBlank()
                ? "application/octet-stream"
                : request.contentType();
        return new UploadUrlResponse(key, s3Service.presignedPutUrl(key, contentType));
    }

    private ClassNoteResponse toResponse(ClassNote note, Long callerProfileId) {
        String status = note.getIndexStatus();
        String message = note.getIndexMessage();
        if ("PENDING".equals(status) && note.getIndexStartedAt() != null
                && note.getIndexStartedAt().plus(INDEX_STUCK_AFTER).isBefore(Instant.now())) {
            status = "FAILED";
            message = INDEX_STUCK_MESSAGE;
        }
        NoteAttachmentDto attachment = note.getAttachmentKind() == null ? null
                : new NoteAttachmentDto(
                        note.getAttachmentKind(),
                        note.getAttachmentUrl(),
                        note.getAttachmentName(),
                        note.getAttachmentType(),
                        note.getAttachmentSize(),
                        note.getAttachmentKey(),
                        note.getAttachmentKey() != null
                                ? s3Service.presignedGetUrl(note.getAttachmentKey())
                                : note.getAttachmentData());
        Profile author = note.getAuthor();
        return new ClassNoteResponse(
                note.getId(),
                note.getTitle(),
                note.getBody(),
                attachment,
                note.getSubject().getId(),
                note.getSubject().getName(),
                note.getTopic(),
                status,
                message,
                (author.getFirstName() + " " + author.getLastName()).trim(),
                note.getCreatedAt(),
                author.getId().equals(callerProfileId));
    }

    private static String trimmed(String value) {
        return value == null ? "" : value.trim();
    }

    private static ApiException bad(String message) {
        return new ApiException(message, HttpStatus.BAD_REQUEST);
    }
}
