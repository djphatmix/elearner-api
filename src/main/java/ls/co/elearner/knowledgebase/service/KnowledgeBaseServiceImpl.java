package ls.co.elearner.knowledgebase.service;

import ls.co.elearner.exception.IngestException;
import ls.co.elearner.knowledgebase.util.TextExtractor;
import ls.co.elearner.note.dto.IngestNoteRequest;
import ls.co.elearner.note.dto.SearchRequest;
import ls.co.elearner.note.dto.TopicRename;
import ls.co.elearner.storage.AwsS3Service;
import ls.co.elearner.utils.IngestInputs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * The knowledge base used by notes ingestion and quiz question generation, backed by a Qdrant collection
 * (via Spring AI's {@code VectorStore}) and OpenAI embeddings.
 *
 * Each chunk of a note is stored as a {@code Document} whose metadata carries everything the UI and the
 * quiz generator need to scope a search: the school, class, grade (and its level), subject and topic, plus
 * a case/spacing-insensitive {@code topicKey} used for matching and for topic renames.
 */
@Service
public class KnowledgeBaseServiceImpl implements KnowledgeBaseService {

    private static final Logger logger = LoggerFactory.getLogger(KnowledgeBaseServiceImpl.class);

    /** Characters per chunk, and how much of the previous chunk a new one repeats, so a fact split across the
     * boundary is not fully stranded in one isolated piece. */
    private static final int CHUNK_SIZE = 1500;
    private static final int CHUNK_OVERLAP = 200;
    private static final int DEFAULT_SEARCH_LIMIT = 5;
    private static final int MAXIMUM_SEARCH_LIMIT = 20;
    private static final int MAXIMUM_QUESTION_LENGTH = 1000;

    private static final String META_SCHOOL_ID = "schoolId";
    private static final String META_CLASS_ID = "classId";
    private static final String META_CLASS_LABEL = "classLabel";
    private static final String META_GRADE_ID = "gradeId";
    private static final String META_GRADE_NAME = "gradeName";
    private static final String META_GRADE_LEVEL = "gradeLevel";
    private static final String META_SUBJECT_ID = "subjectId";
    private static final String META_SUBJECT_NAME = "subjectName";
    private static final String META_TOPIC = "topic";
    private static final String META_TOPIC_KEY = "topicKey";
    private static final String META_NOTE_ID = "noteId";
    private static final String META_TITLE = "title";
    private static final String META_AUTHOR_NAME = "authorName";

    private final VectorStore vectorStore;
    private final AwsS3Service awsS3Service;

    public KnowledgeBaseServiceImpl(VectorStore vectorStore, AwsS3Service awsS3Service) {
        this.vectorStore = vectorStore;
        this.awsS3Service = awsS3Service;
    }

    @Override
    public List<String> ingestNote(IngestNoteRequest ingestNoteRequest) {
        List<String> warnings = new ArrayList<>();
        String noteBodyText = ingestNoteRequest.body() == null ? "" : ingestNoteRequest.body().strip();
        StringBuilder combinedText = new StringBuilder(noteBodyText);

        String attachmentKey = ingestNoteRequest.attachmentKey();
        if (attachmentKey != null && !attachmentKey.isBlank()) {
            String extension = TextExtractor.extensionOf(ingestNoteRequest.attachmentName());
            byte[] fileBytes = awsS3Service.readBytes(attachmentKey);
            String extractedText = TextExtractor.extract(fileBytes, extension).strip();
            if (extractedText.isEmpty()) {
                warnings.add("The uploaded file had no text that could be read");
            } else {
                if (!combinedText.isEmpty()) {
                    combinedText.append("\n\n");
                }
                combinedText.append(extractedText);
            }
        }

        // Replace anything stored earlier for this note before (re-)adding it.
        deleteNote(ingestNoteRequest.schoolId(), ingestNoteRequest.noteId());

        List<String> chunks = chunk(combinedText.toString());
        if (chunks.isEmpty()) {
            warnings.add("Nothing was stored: the note had no text");
            return warnings;
        }

        String topicKey = topicKeyOf(ingestNoteRequest.topic());
        List<Document> documents = new ArrayList<>(chunks.size());
        for (int chunkIndex = 0; chunkIndex < chunks.size(); chunkIndex++) {
            Map<String, Object> metadata = new HashMap<>();
            metadata.put(META_SCHOOL_ID, ingestNoteRequest.schoolId());
            metadata.put(META_CLASS_ID, ingestNoteRequest.classId());
            metadata.put(META_CLASS_LABEL, nullToEmpty(ingestNoteRequest.classLabel()));
            metadata.put(META_GRADE_ID, ingestNoteRequest.gradeId());
            metadata.put(META_GRADE_NAME, nullToEmpty(ingestNoteRequest.gradeName()));
            metadata.put(META_GRADE_LEVEL, ingestNoteRequest.gradeLevel());
            metadata.put(META_SUBJECT_ID, ingestNoteRequest.subjectId());
            metadata.put(META_SUBJECT_NAME, nullToEmpty(ingestNoteRequest.subjectName()));
            metadata.put(META_TOPIC, ingestNoteRequest.topic());
            metadata.put(META_TOPIC_KEY, topicKey);
            metadata.put(META_NOTE_ID, ingestNoteRequest.noteId());
            metadata.put(META_TITLE, nullToEmpty(ingestNoteRequest.title()));
            metadata.put(META_AUTHOR_NAME, nullToEmpty(ingestNoteRequest.authorName()));
            // A fresh id each time: the note's old chunks were just deleted, and a note may need more or fewer
            // chunks than it did before.
            documents.add(new Document(UUID.randomUUID().toString(), chunks.get(chunkIndex), metadata));
        }

        try {
            vectorStore.add(documents);
        } catch (RuntimeException vectorStoreException) {
            logger.error("Could not store note {} in the knowledge base", ingestNoteRequest.noteId(), vectorStoreException);
            throw new IngestException(HttpStatus.SERVICE_UNAVAILABLE, "The knowledge base could not be reached");
        }
        return warnings;
    }

    @Override
    public void deleteNote(String schoolId, String noteId) {
        Filter.Expression filterExpression = new FilterExpressionBuilder()
                .and(
                        new FilterExpressionBuilder().eq(META_SCHOOL_ID, schoolId),
                        new FilterExpressionBuilder().eq(META_NOTE_ID, noteId))
                .build();
        try {
            vectorStore.delete(filterExpression);
        } catch (RuntimeException vectorStoreException) {
            logger.error("Could not delete note {} from the knowledge base", noteId, vectorStoreException);
            throw new IngestException(HttpStatus.SERVICE_UNAVAILABLE, "The knowledge base could not be reached");
        }
    }

    /**
     * Only stored metadata changes here, so every chunk filed under a renamed topic is fetched, re-added with
     * the new topic (and topic key), and the old copies removed. There is no in-place metadata update in the
     * {@code VectorStore} API, so a fetch/re-add/delete is the straightforward way to do it.
     */
    @Override
    public void renameTopics(String schoolId, String subjectId, List<TopicRename> renames) {
        for (TopicRename rename : renames) {
            String fromTopicKey = topicKeyOf(rename.from());
            String toTopic = rename.to();
            String toTopicKey = topicKeyOf(toTopic);
            if (fromTopicKey.equals(toTopicKey)) {
                continue;
            }
            FilterExpressionBuilder filterExpressionBuilder = new FilterExpressionBuilder();
            Filter.Expression filterExpression = filterExpressionBuilder.and(
                    filterExpressionBuilder.and(
                            filterExpressionBuilder.eq(META_SCHOOL_ID, schoolId),
                            filterExpressionBuilder.eq(META_SUBJECT_ID, subjectId)),
                    filterExpressionBuilder.eq(META_TOPIC_KEY, fromTopicKey))
                    .build();
            List<Document> matchingDocuments = vectorStore.similaritySearch(
                    org.springframework.ai.vectorstore.SearchRequest.builder()
                            .query(rename.from())
                            .topK(10_000)
                            .similarityThresholdAll()
                            .filterExpression(filterExpression)
                            .build());
            if (matchingDocuments.isEmpty()) {
                continue;
            }
            List<Document> renamedDocuments = new ArrayList<>(matchingDocuments.size());
            for (Document matchingDocument : matchingDocuments) {
                Map<String, Object> metadata = new HashMap<>(matchingDocument.getMetadata());
                metadata.put(META_TOPIC, toTopic);
                metadata.put(META_TOPIC_KEY, toTopicKey);
                renamedDocuments.add(new Document(UUID.randomUUID().toString(), matchingDocument.getText(), metadata));
            }
            try {
                vectorStore.delete(filterExpression);
                vectorStore.add(renamedDocuments);
            } catch (RuntimeException vectorStoreException) {
                logger.error("Could not rename topic for subject {}", subjectId, vectorStoreException);
                throw new IngestException(HttpStatus.SERVICE_UNAVAILABLE, "The knowledge base could not be reached");
            }
        }
    }

    @Override
    public Map<String, Object> search(SearchRequest searchRequest) {
        String cleanedQuestion = IngestInputs.cleanText(searchRequest.question(), MAXIMUM_QUESTION_LENGTH);
        int resultLimit = searchRequest.limit() == null
                ? DEFAULT_SEARCH_LIMIT
                : Math.max(1, Math.min(searchRequest.limit(), MAXIMUM_SEARCH_LIMIT));

        FilterExpressionBuilder filterExpressionBuilder = new FilterExpressionBuilder();
        FilterExpressionBuilder.Op filterOp = filterExpressionBuilder.and(
                filterExpressionBuilder.eq(META_SCHOOL_ID, searchRequest.schoolId()),
                filterExpressionBuilder.lte(META_GRADE_LEVEL, searchRequest.gradeLevel()));
        if (searchRequest.subjectId() != null && !searchRequest.subjectId().isBlank()) {
            filterOp = filterExpressionBuilder.and(filterOp,
                    filterExpressionBuilder.eq(META_SUBJECT_ID, searchRequest.subjectId()));
        }
        if (searchRequest.topic() != null && !searchRequest.topic().isBlank()) {
            filterOp = filterExpressionBuilder.and(filterOp,
                    filterExpressionBuilder.eq(META_TOPIC_KEY, topicKeyOf(searchRequest.topic())));
        }
        Filter.Expression filterExpression = filterOp.build();

        List<Document> matchingDocuments;
        try {
            matchingDocuments = vectorStore.similaritySearch(org.springframework.ai.vectorstore.SearchRequest.builder()
                    .query(cleanedQuestion)
                    .topK(resultLimit)
                    .filterExpression(filterExpression)
                    .build());
        } catch (RuntimeException vectorStoreException) {
            logger.error("Could not search the knowledge base", vectorStoreException);
            throw new IngestException(HttpStatus.SERVICE_UNAVAILABLE, "The knowledge base could not be reached");
        }

        List<Map<String, Object>> results = matchingDocuments.stream().map(this::toResultEntry).toList();
        return Map.of("results", results);
    }

    @Override
    public List<KnowledgeChunk> retrieveForQuiz(String schoolId, String gradeId, String subjectId, String topic, int maxChunks) {
        FilterExpressionBuilder filterExpressionBuilder = new FilterExpressionBuilder();
        FilterExpressionBuilder.Op filterOp = filterExpressionBuilder.and(
                filterExpressionBuilder.and(
                        filterExpressionBuilder.eq(META_SCHOOL_ID, schoolId),
                        filterExpressionBuilder.eq(META_GRADE_ID, gradeId)),
                filterExpressionBuilder.eq(META_SUBJECT_ID, subjectId));
        if (topic != null && !topic.isBlank()) {
            filterOp = filterExpressionBuilder.and(filterOp,
                    filterExpressionBuilder.eq(META_TOPIC_KEY, topicKeyOf(topic)));
        }
        Filter.Expression filterExpression = filterOp.build();

        // There is no real "question" to search by here: a quiz draws on the whole topic, not on what is
        // closest to a single sentence, so the query text is the topic (or subject) itself and every stored
        // chunk within the filter is eligible.
        String queryText = (topic == null || topic.isBlank()) ? subjectId : topic;
        List<Document> matchingDocuments;
        try {
            matchingDocuments = vectorStore.similaritySearch(org.springframework.ai.vectorstore.SearchRequest.builder()
                    .query(queryText)
                    .topK(maxChunks)
                    .similarityThresholdAll()
                    .filterExpression(filterExpression)
                    .build());
        } catch (RuntimeException vectorStoreException) {
            logger.error("Could not retrieve knowledge base content for a quiz", vectorStoreException);
            throw new IngestException(HttpStatus.SERVICE_UNAVAILABLE, "The knowledge base could not be reached");
        }

        return matchingDocuments.stream()
                .map(document -> new KnowledgeChunk(
                        String.valueOf(document.getMetadata().get(META_NOTE_ID)),
                        String.valueOf(document.getMetadata().getOrDefault(META_TITLE, "")),
                        String.valueOf(document.getMetadata().getOrDefault(META_TOPIC, "")),
                        document.getText()))
                .toList();
    }

    @Override
    public List<String> listTopics(String schoolId, String gradeId, String subjectId) {
        FilterExpressionBuilder filterExpressionBuilder = new FilterExpressionBuilder();
        Filter.Expression filterExpression = filterExpressionBuilder.and(
                        filterExpressionBuilder.and(
                                filterExpressionBuilder.eq(META_SCHOOL_ID, schoolId),
                                filterExpressionBuilder.eq(META_GRADE_ID, gradeId)),
                        filterExpressionBuilder.eq(META_SUBJECT_ID, subjectId))
                .build();

        List<Document> matchingDocuments;
        try {
            matchingDocuments = vectorStore.similaritySearch(org.springframework.ai.vectorstore.SearchRequest.builder()
                    .query(subjectId)
                    .topK(10_000)
                    .similarityThresholdAll()
                    .filterExpression(filterExpression)
                    .build());
        } catch (RuntimeException vectorStoreException) {
            logger.error("Could not list knowledge base topics", vectorStoreException);
            throw new IngestException(HttpStatus.SERVICE_UNAVAILABLE, "The knowledge base could not be reached");
        }

        Map<String, String> topicsByKey = new HashMap<>();
        for (Document document : matchingDocuments) {
            Object topic = document.getMetadata().get(META_TOPIC);
            if (topic == null || String.valueOf(topic).isBlank()) {
                continue;
            }
            topicsByKey.putIfAbsent(topicKeyOf(String.valueOf(topic)), String.valueOf(topic));
        }
        return topicsByKey.values().stream().sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }

    private Map<String, Object> toResultEntry(Document document) {
        Map<String, Object> entry = new HashMap<>(document.getMetadata());
        entry.put("text", document.getText());
        return entry;
    }

    /** Splits text into overlapping, roughly paragraph-aligned chunks. Blank text yields no chunks. */
    private static List<String> chunk(String text) {
        String normalizedText = text.strip();
        if (normalizedText.isEmpty()) {
            return List.of();
        }
        if (normalizedText.length() <= CHUNK_SIZE) {
            return List.of(normalizedText);
        }
        List<String> chunks = new ArrayList<>();
        int start = 0;
        while (start < normalizedText.length()) {
            int end = Math.min(start + CHUNK_SIZE, normalizedText.length());
            if (end < normalizedText.length()) {
                // Prefer to break on a paragraph or sentence boundary close to the limit, so a word is not cut
                // in half.
                int breakAt = lastBreakPoint(normalizedText, start, end);
                if (breakAt > start) {
                    end = breakAt;
                }
            }
            chunks.add(normalizedText.substring(start, end).strip());
            if (end >= normalizedText.length()) {
                break;
            }
            start = Math.max(end - CHUNK_OVERLAP, start + 1);
        }
        return chunks;
    }

    private static final Pattern BREAK_PATTERN = Pattern.compile("[.!?]\\s|\\n\\n");

    private static int lastBreakPoint(String text, int start, int end) {
        var matcher = BREAK_PATTERN.matcher(text.substring(start, end));
        int lastMatchEnd = -1;
        while (matcher.find()) {
            lastMatchEnd = matcher.end();
        }
        return lastMatchEnd < 0 ? -1 : start + lastMatchEnd;
    }

    private static String topicKeyOf(String topic) {
        return topic == null ? "" : topic.replaceAll("\\s+", " ").strip().toLowerCase(Locale.ROOT);
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
