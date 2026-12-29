package ls.co.elearner.note.service;

import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.classnote.entity.ClassNote;
import ls.co.elearner.classnote.service.ClassNoteService;
import ls.co.elearner.exception.IngestException;
import ls.co.elearner.knowledgebase.service.KnowledgeBaseService;
import ls.co.elearner.knowledgebase.util.TextExtractor;
import ls.co.elearner.note.dto.IngestNoteRequest;
import ls.co.elearner.note.dto.RenameTopicsRequest;
import ls.co.elearner.note.dto.SearchRequest;
import ls.co.elearner.note.dto.TopicRename;
import ls.co.elearner.utils.IngestInputs;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Hands teacher notes to the knowledge base (Qdrant, via Spring AI's {@code VectorStore}), which embeds
 * them with OpenAI and keeps them available for search and for quiz question generation.
 */
@Service
public class NoteServiceImpl implements NoteService {

    private static final Set<String> SUPPORTED_FILE_EXTENSIONS = Set.of("txt", "pdf", "doc", "docx");
    private static final int MAXIMUM_TITLE_LENGTH = 120;
    private static final int MAXIMUM_BODY_LENGTH = 5000;
    private static final int MAXIMUM_LABEL_LENGTH = 120;
    private static final int MAXIMUM_TOPIC_RENAMES = 100;

    private static final Pattern NUMBER = Pattern.compile("\\d+");

    private final KnowledgeBaseService knowledgeBaseService;
    private final ClassNoteService classNoteService;

    public NoteServiceImpl(KnowledgeBaseService knowledgeBaseService, ClassNoteService classNoteService) {
        this.knowledgeBaseService = knowledgeBaseService;
        this.classNoteService = classNoteService;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> ingestNoteIntoKnowledgeBase(AuthenticatedUser caller, IngestNoteRequest ingestNoteRequest) {
        if (ingestNoteRequest.classNoteId() == null) {
            throw new IngestException(HttpStatus.BAD_REQUEST, "classNoteId is required");
        }
        IngestInputs.requireIdentifier("noteId", ingestNoteRequest.noteId());
        String cleanedTopicName = IngestInputs.cleanTopicName(ingestNoteRequest.topic());
        String cleanedTitle = IngestInputs.cleanText(ingestNoteRequest.title(), MAXIMUM_TITLE_LENGTH);
        if (cleanedTitle.isBlank()) {
            throw IngestInputs.badRequest("Title is required");
        }
        String noteBodyText = ingestNoteRequest.body() == null ? "" : ingestNoteRequest.body().strip();
        if (noteBodyText.length() > MAXIMUM_BODY_LENGTH) {
            throw IngestInputs.badRequest("Notes can be up to " + MAXIMUM_BODY_LENGTH + " characters");
        }
        String attachmentKey = ingestNoteRequest.attachmentKey();
        boolean hasAttachment = attachmentKey != null && !attachmentKey.isBlank();
        if (noteBodyText.isEmpty() && !hasAttachment) {
            throw IngestInputs.badRequest("Send the note text, a file, or both");
        }
        if (hasAttachment) {
            requireSupportedExtension(ingestNoteRequest.attachmentName());
            if (attachmentKey.contains("..") || attachmentKey.startsWith("/")) {
                throw IngestInputs.badRequest("The file key is not valid");
            }
        }

        ClassNote note = classNoteService.requireIngestableNote(caller, ingestNoteRequest.classNoteId(), attachmentKey);
        var group = note.getGroup();
        var grade = group.getGrade();
        String schoolId = String.valueOf(grade.getAccount().getId());

        IngestNoteRequest cleanedRequest = new IngestNoteRequest(
                schoolId, String.valueOf(group.getId()),
                IngestInputs.cleanText(group.getName(), MAXIMUM_LABEL_LENGTH),
                String.valueOf(grade.getId()), IngestInputs.cleanText(grade.getName(), MAXIMUM_LABEL_LENGTH),
                gradeLevelOf(grade.getName()), String.valueOf(note.getSubject().getId()),
                IngestInputs.cleanText(note.getSubject().getName(), MAXIMUM_LABEL_LENGTH), cleanedTopicName,
                ingestNoteRequest.noteId(), cleanedTitle,
                IngestInputs.cleanText(ingestNoteRequest.authorName(), MAXIMUM_LABEL_LENGTH), noteBodyText,
                hasAttachment ? attachmentKey : null, ingestNoteRequest.attachmentName(),
                ingestNoteRequest.classNoteId());

        List<String> warnings = knowledgeBaseService.ingestNote(cleanedRequest);
        return Map.of("noteId", ingestNoteRequest.noteId(), "warnings", warnings);
    }

    private static int gradeLevelOf(String gradeName) {
        Matcher matcher = NUMBER.matcher(gradeName == null ? "" : gradeName);
        return matcher.find() ? Integer.parseInt(matcher.group()) : 0;
    }

    @Override
    public Map<String, Object> deleteNoteFromKnowledgeBase(String schoolId, String noteId) {
        IngestInputs.requireIdentifier("schoolId", schoolId);
        IngestInputs.requireIdentifier("noteId", noteId);
        knowledgeBaseService.deleteNote(schoolId, noteId);
        return Map.of("noteId", noteId, "deleted", true);
    }

    /**
     * Re-files what was ingested under a subject's topics under new topic names (an admin renamed topics, or
     * merged one into another). All changes are worked out from the topics as they are now, so a swap or a chain
     * does what was asked.
     */
    @Override
    public Map<String, Object> renameSubjectTopicsInKnowledgeBase(RenameTopicsRequest renameTopicsRequest) {
        IngestInputs.requireIdentifier("schoolId", renameTopicsRequest.schoolId());
        IngestInputs.requireIdentifier("subjectId", renameTopicsRequest.subjectId());
        List<TopicRename> topicRenames = renameTopicsRequest.renames();
        if (topicRenames == null || topicRenames.isEmpty() || topicRenames.size() > MAXIMUM_TOPIC_RENAMES) {
            throw IngestInputs.badRequest("Send between 1 and " + MAXIMUM_TOPIC_RENAMES + " topic changes");
        }
        List<TopicRename> cleanedTopicRenames = topicRenames.stream()
                .map(topicRename -> {
                    if (topicRename == null) {
                        throw IngestInputs.badRequest("Each topic change needs a from and a to");
                    }
                    return new TopicRename(IngestInputs.cleanTopicName(topicRename.from()),
                            IngestInputs.cleanTopicName(topicRename.to()));
                })
                .toList();
        knowledgeBaseService.renameTopics(renameTopicsRequest.schoolId(), renameTopicsRequest.subjectId(), cleanedTopicRenames);
        return Map.of("subjectId", renameTopicsRequest.subjectId(), "renamed", cleanedTopicRenames.size());
    }

    /**
     * The chunks closest to a question that the asker may see: the same school, and content written
     * for the asker's grade level or any level below it.
     */
    @Override
    public Map<String, Object> searchKnowledgeBaseForQuestion(SearchRequest searchRequest) {
        IngestInputs.requireIdentifier("schoolId", searchRequest.schoolId());
        IngestInputs.requireGradeLevel(searchRequest.gradeLevel());
        if (searchRequest.subjectId() != null && !searchRequest.subjectId().isBlank()) {
            IngestInputs.requireIdentifier("subjectId", searchRequest.subjectId());
        }
        return knowledgeBaseService.search(searchRequest);
    }

    private static void requireSupportedExtension(String fileName) {
        String fileExtension = TextExtractor.extensionOf(fileName);
        if (!SUPPORTED_FILE_EXTENSIONS.contains(fileExtension)) {
            throw new IngestException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Only txt, pdf, doc and docx files can be ingested");
        }
    }
}
