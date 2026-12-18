package ls.co.elearner.note.service;

import ls.co.elearner.exception.IngestException;
import ls.co.elearner.knowledgebase.service.KnowledgeBaseService;
import ls.co.elearner.note.dto.IngestNoteRequest;
import ls.co.elearner.note.dto.RenameTopicsRequest;
import ls.co.elearner.note.dto.SearchRequest;
import ls.co.elearner.note.dto.TopicRename;
import ls.co.elearner.utils.IngestInputs;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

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

    private final KnowledgeBaseService knowledgeBaseService;

    public NoteServiceImpl(KnowledgeBaseService knowledgeBaseService) {
        this.knowledgeBaseService = knowledgeBaseService;
    }

    @Override
    public Map<String, Object> ingestNoteIntoKnowledgeBase(IngestNoteRequest ingestNoteRequest) {
        IngestInputs.requireIdentifier("schoolId", ingestNoteRequest.schoolId());
        IngestInputs.requireIdentifier("classId", ingestNoteRequest.classId());
        IngestInputs.requireIdentifier("gradeId", ingestNoteRequest.gradeId());
        IngestInputs.requireGradeLevel(ingestNoteRequest.gradeLevel());
        IngestInputs.requireIdentifier("subjectId", ingestNoteRequest.subjectId());
        String cleanedTopicName = IngestInputs.cleanTopicName(ingestNoteRequest.topic());
        IngestInputs.requireIdentifier("noteId", ingestNoteRequest.noteId());
        String cleanedTitle = IngestInputs.cleanText(ingestNoteRequest.title(), MAXIMUM_TITLE_LENGTH);
        if (cleanedTitle.isBlank()) {
            throw IngestInputs.badRequest("Title is required");
        }
        String noteBodyText = ingestNoteRequest.body() == null ? "" : ingestNoteRequest.body().strip();
        if (noteBodyText.length() > MAXIMUM_BODY_LENGTH) {
            throw IngestInputs.badRequest("Notes can be up to " + MAXIMUM_BODY_LENGTH + " characters");
        }
        MultipartFile uploadedFile = ingestNoteRequest.file();
        boolean hasUploadedFile = uploadedFile != null && !uploadedFile.isEmpty();
        if (noteBodyText.isEmpty() && !hasUploadedFile) {
            throw IngestInputs.badRequest("Send the note text, a file, or both");
        }
        if (hasUploadedFile) {
            requireSupportedExtension(uploadedFile);
        }

        IngestNoteRequest cleanedRequest = new IngestNoteRequest(
                ingestNoteRequest.schoolId(), ingestNoteRequest.classId(),
                IngestInputs.cleanText(ingestNoteRequest.classLabel(), MAXIMUM_LABEL_LENGTH),
                ingestNoteRequest.gradeId(), IngestInputs.cleanText(ingestNoteRequest.gradeName(), MAXIMUM_LABEL_LENGTH),
                ingestNoteRequest.gradeLevel(), ingestNoteRequest.subjectId(),
                IngestInputs.cleanText(ingestNoteRequest.subjectName(), MAXIMUM_LABEL_LENGTH), cleanedTopicName,
                ingestNoteRequest.noteId(), cleanedTitle,
                IngestInputs.cleanText(ingestNoteRequest.authorName(), MAXIMUM_LABEL_LENGTH), noteBodyText, uploadedFile);

        List<String> warnings = knowledgeBaseService.ingestNote(cleanedRequest);
        return Map.of("noteId", ingestNoteRequest.noteId(), "warnings", warnings);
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

    private static void requireSupportedExtension(MultipartFile uploadedFile) {
        String fileName = uploadedFile.getOriginalFilename() == null ? "" : uploadedFile.getOriginalFilename();
        int lastDotPosition = fileName.lastIndexOf('.');
        String fileExtension = lastDotPosition < 0 ? "" : fileName.substring(lastDotPosition + 1).toLowerCase(Locale.ROOT);
        if (!SUPPORTED_FILE_EXTENSIONS.contains(fileExtension)) {
            throw new IngestException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Only txt, pdf, doc and docx files can be ingested");
        }
    }
}
