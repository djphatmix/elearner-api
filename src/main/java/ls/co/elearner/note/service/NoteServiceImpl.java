package ls.co.elearner.note.service;

import ls.co.elearner.exception.IngestException;
import ls.co.elearner.knowledgebase.repository.KnowledgeBaseRepository;
import ls.co.elearner.note.dto.IngestNoteRequest;
import ls.co.elearner.note.dto.RenameTopicsRequest;
import ls.co.elearner.note.dto.SearchRequest;
import ls.co.elearner.note.dto.TopicRename;
import ls.co.elearner.utils.IngestInputs;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Hands teacher notes to elearner-ai/ingest_notes.py, which embeds them with OpenAI and keeps them in a
 * local ChromaDB.
 *
 * Every value that reaches the command line is validated first, and the process is started with an
 * argument list (no shell), so a title like "; rm -rf /" is just text.
 */
@Service
public class NoteServiceImpl implements NoteService {

    private static final Logger logger = LoggerFactory.getLogger(NoteServiceImpl.class);
    private static final Set<String> SUPPORTED_FILE_EXTENSIONS = Set.of("txt", "pdf", "doc", "docx");
    private static final int MAXIMUM_TITLE_LENGTH = 120;
    private static final int MAXIMUM_BODY_LENGTH = 5000;
    private static final int MAXIMUM_LABEL_LENGTH = 120;
    private static final int MAXIMUM_QUESTION_LENGTH = 1000;
    private static final int MAXIMUM_TOPIC_RENAMES = 100;
    private static final int DEFAULT_SEARCH_LIMIT = 5;
    private static final int MAXIMUM_SEARCH_LIMIT = 20;
    private static final int MAXIMUM_STORED_FILE_NAME_LENGTH = 200;
    private static final ObjectMapper JSON_MAPPER = new ObjectMapper();

    private final KnowledgeBaseRepository knowledgeBaseRepository;

    public NoteServiceImpl(KnowledgeBaseRepository knowledgeBaseRepository) {
        this.knowledgeBaseRepository = knowledgeBaseRepository;
    }

    @Override
    public Map<String, Object> ingestNoteIntoKnowledgeBase(IngestNoteRequest ingestNoteRequest) {
        IngestInputs.requireIdentifier("schoolId", ingestNoteRequest.schoolId());
        IngestInputs.requireIdentifier("classId", ingestNoteRequest.classId());
        IngestInputs.requireIdentifier("gradeId", ingestNoteRequest.gradeId());
        int validatedGradeLevel = IngestInputs.requireGradeLevel(ingestNoteRequest.gradeLevel());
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
        String uploadedFileExtension = hasUploadedFile ? extensionOfUploadedFile(uploadedFile) : "";

        Path stagingDirectory = null;
        try {
            stagingDirectory = Files.createTempDirectory("elearner-ingest-");
            List<String> scriptArguments = new ArrayList<>(List.of(
                    "ingest",
                    "--school=" + ingestNoteRequest.schoolId(),
                    "--class-id=" + ingestNoteRequest.classId(),
                    "--class-label=" + IngestInputs.cleanText(ingestNoteRequest.classLabel(), MAXIMUM_LABEL_LENGTH),
                    "--grade-id=" + ingestNoteRequest.gradeId(),
                    "--grade-name=" + IngestInputs.cleanText(ingestNoteRequest.gradeName(), MAXIMUM_LABEL_LENGTH),
                    "--grade-level=" + validatedGradeLevel,
                    "--subject-id=" + ingestNoteRequest.subjectId(),
                    "--subject-name=" + IngestInputs.cleanText(ingestNoteRequest.subjectName(), MAXIMUM_LABEL_LENGTH),
                    "--topic=" + cleanedTopicName,
                    "--note-id=" + ingestNoteRequest.noteId(),
                    "--title=" + cleanedTitle,
                    "--author=" + IngestInputs.cleanText(ingestNoteRequest.authorName(), MAXIMUM_LABEL_LENGTH)));
            if (!noteBodyText.isEmpty()) {
                Path bodyTextFile = stagingDirectory.resolve("body.txt");
                Files.writeString(bodyTextFile, noteBodyText, StandardCharsets.UTF_8);
                scriptArguments.add("--body-file=" + bodyTextFile);
            }
            if (hasUploadedFile) {
                // The stored name is generated here; the visitor's file name only becomes metadata.
                Path stagedUploadFile = stagingDirectory.resolve("upload." + uploadedFileExtension);
                uploadedFile.transferTo(stagedUploadFile);
                scriptArguments.add("--file=" + stagedUploadFile);
                scriptArguments.add("--filename=" + IngestInputs.cleanText(originalFileNameOf(uploadedFile), MAXIMUM_STORED_FILE_NAME_LENGTH));
            }
            return knowledgeBaseRepository.runIngestionScript(scriptArguments);
        } catch (IOException ioException) {
            logger.error("Could not stage the upload", ioException);
            throw new IngestException(HttpStatus.INTERNAL_SERVER_ERROR, "The upload could not be processed");
        } finally {
            IngestInputs.deleteRecursivelyQuietly(stagingDirectory);
        }
    }

    @Override
    public Map<String, Object> deleteNoteFromKnowledgeBase(String schoolId, String noteId) {
        IngestInputs.requireIdentifier("schoolId", schoolId);
        IngestInputs.requireIdentifier("noteId", noteId);
        return knowledgeBaseRepository.runIngestionScript(List.of("delete", "--school=" + schoolId, "--note-id=" + noteId));
    }

    /**
     * Re-files what was ingested under a subject's topics under new topic names (an admin renamed topics, or
     * merged one into another). All changes are worked out from the topics as they are now, so a swap or a chain
     * does what was asked. Only stored metadata changes, so it is quick and costs nothing at OpenAI.
     */
    @Override
    public Map<String, Object> renameSubjectTopicsInKnowledgeBase(RenameTopicsRequest renameTopicsRequest) {
        IngestInputs.requireIdentifier("schoolId", renameTopicsRequest.schoolId());
        IngestInputs.requireIdentifier("subjectId", renameTopicsRequest.subjectId());
        List<TopicRename> topicRenames = renameTopicsRequest.renames();
        if (topicRenames == null || topicRenames.isEmpty() || topicRenames.size() > MAXIMUM_TOPIC_RENAMES) {
            throw IngestInputs.badRequest("Send between 1 and " + MAXIMUM_TOPIC_RENAMES + " topic changes");
        }
        List<Map<String, String>> cleanedTopicRenames = new ArrayList<>();
        for (TopicRename topicRename : topicRenames) {
            if (topicRename == null) {
                throw IngestInputs.badRequest("Each topic change needs a from and a to");
            }
            cleanedTopicRenames.add(Map.of(
                    "from", IngestInputs.cleanTopicName(topicRename.from()),
                    "to", IngestInputs.cleanTopicName(topicRename.to())));
        }

        Path stagingDirectory = null;
        try {
            stagingDirectory = Files.createTempDirectory("elearner-topics-");
            // A file, not arguments: up to a hundred changes are too many for a command line.
            Path renamesFile = stagingDirectory.resolve("renames.json");
            Files.writeString(renamesFile, JSON_MAPPER.writeValueAsString(cleanedTopicRenames), StandardCharsets.UTF_8);
            return knowledgeBaseRepository.runIngestionScript(List.of(
                    "rename-topics",
                    "--school=" + renameTopicsRequest.schoolId(),
                    "--subject-id=" + renameTopicsRequest.subjectId(),
                    "--renames-file=" + renamesFile));
        } catch (IOException ioException) {
            logger.error("Could not stage the topic changes", ioException);
            throw new IngestException(HttpStatus.INTERNAL_SERVER_ERROR, "The topic changes could not be processed");
        } finally {
            IngestInputs.deleteRecursivelyQuietly(stagingDirectory);
        }
    }

    /**
     * The chunks closest to a question that the asker may see: the same school, and content written
     * for the asker's grade level or any level below it.
     */
    @Override
    public Map<String, Object> searchKnowledgeBaseForQuestion(SearchRequest searchRequest) {
        IngestInputs.requireIdentifier("schoolId", searchRequest.schoolId());
        int validatedGradeLevel = IngestInputs.requireGradeLevel(searchRequest.gradeLevel());
        String cleanedQuestion = IngestInputs.cleanText(searchRequest.question(), MAXIMUM_QUESTION_LENGTH);
        if (cleanedQuestion.isBlank()) {
            throw IngestInputs.badRequest("Question is required");
        }
        int resultLimit = searchRequest.limit() == null
                ? DEFAULT_SEARCH_LIMIT
                : Math.max(1, Math.min(searchRequest.limit(), MAXIMUM_SEARCH_LIMIT));
        List<String> scriptArguments = new ArrayList<>(List.of(
                "search",
                "--school=" + searchRequest.schoolId(),
                "--grade-level=" + validatedGradeLevel,
                "--question=" + cleanedQuestion,
                "--limit=" + resultLimit));
        // Both filters are optional: leave them out to search every subject and topic the asker may see.
        if (searchRequest.subjectId() != null && !searchRequest.subjectId().isBlank()) {
            IngestInputs.requireIdentifier("subjectId", searchRequest.subjectId());
            scriptArguments.add("--subject-id=" + searchRequest.subjectId());
        }
        if (searchRequest.topic() != null && !searchRequest.topic().isBlank()) {
            scriptArguments.add("--topic=" + IngestInputs.cleanTopicName(searchRequest.topic()));
        }
        return knowledgeBaseRepository.runIngestionScript(scriptArguments);
    }

    private static String extensionOfUploadedFile(MultipartFile uploadedFile) {
        String fileName = originalFileNameOf(uploadedFile);
        int lastDotPosition = fileName.lastIndexOf('.');
        String fileExtension = lastDotPosition < 0 ? "" : fileName.substring(lastDotPosition + 1).toLowerCase(Locale.ROOT);
        if (!SUPPORTED_FILE_EXTENSIONS.contains(fileExtension)) {
            throw new IngestException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Only txt, pdf, doc and docx files can be ingested");
        }
        return fileExtension;
    }

    /** The uploaded file's own name without any folder part. */
    private static String originalFileNameOf(MultipartFile uploadedFile) {
        String originalName = uploadedFile.getOriginalFilename() == null ? "" : uploadedFile.getOriginalFilename();
        return originalName.substring(Math.max(originalName.lastIndexOf('/'), originalName.lastIndexOf('\\')) + 1);
    }
}
