package ls.co.elearner.quiz.service;

import ls.co.elearner.exception.IngestException;
import ls.co.elearner.knowledgebase.repository.KnowledgeBaseRepository;
import ls.co.elearner.quiz.dto.QuizRequest;
import ls.co.elearner.utils.IngestInputs;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Draft quiz questions written by the chat model from the knowledge base. Nothing is stored here.
 */
@Service
public class QuizServiceImpl implements QuizService {

    private static final Logger logger = LoggerFactory.getLogger(QuizServiceImpl.class);
    private static final int DEFAULT_QUESTION_COUNT = 5;
    private static final int MAXIMUM_QUESTION_COUNT = 20;
    private static final int MAXIMUM_AVOIDED_QUESTIONS = 50;
    private static final int MAXIMUM_AVOIDED_QUESTION_LENGTH = 300;
    private static final ObjectMapper JSON_MAPPER = new ObjectMapper();

    private final KnowledgeBaseRepository knowledgeBaseRepository;

    public QuizServiceImpl(KnowledgeBaseRepository knowledgeBaseRepository) {
        this.knowledgeBaseRepository = knowledgeBaseRepository;
    }

    /**
     * Draft multiple choice questions for one grade, subject and topic, written by the chat model from the
     * content uploaded for exactly that grade. A blank `topic` means a general quiz: the questions are drawn from
     * every topic of the subject. Questions listed in `avoid` are not repeated.
     */
    @Override
    public Map<String, Object> generateQuizQuestionsFromKnowledgeBase(QuizRequest quizRequest) {
        IngestInputs.requireIdentifier("schoolId", quizRequest.schoolId());
        IngestInputs.requireIdentifier("gradeId", quizRequest.gradeId());
        IngestInputs.requireIdentifier("subjectId", quizRequest.subjectId());
        String cleanedTopicName = quizRequest.topic() == null || quizRequest.topic().isBlank()
                ? null
                : IngestInputs.cleanTopicName(quizRequest.topic());
        int questionCount = quizRequest.count() == null ? DEFAULT_QUESTION_COUNT : quizRequest.count();
        if (questionCount < 1 || questionCount > MAXIMUM_QUESTION_COUNT) {
            throw IngestInputs.badRequest("count must be a whole number from 1 to " + MAXIMUM_QUESTION_COUNT);
        }
        List<String> avoidedQuestions = cleanAvoidedQuestions(quizRequest.avoid());

        Path stagingDirectory = null;
        try {
            stagingDirectory = Files.createTempDirectory("elearner-quiz-");
            List<String> scriptArguments = new ArrayList<>(List.of(
                    "quiz",
                    "--school=" + quizRequest.schoolId(),
                    "--grade-id=" + quizRequest.gradeId(),
                    "--subject-id=" + quizRequest.subjectId(),
                    "--count=" + questionCount));
            if (cleanedTopicName != null) {
                scriptArguments.add("--topic=" + cleanedTopicName);
            }
            if (!avoidedQuestions.isEmpty()) {
                // A file, not arguments: fifty questions are too much for a command line.
                Path avoidedQuestionsFile = stagingDirectory.resolve("avoid.json");
                Files.writeString(avoidedQuestionsFile, JSON_MAPPER.writeValueAsString(avoidedQuestions), StandardCharsets.UTF_8);
                scriptArguments.add("--avoid-file=" + avoidedQuestionsFile);
            }
            return knowledgeBaseRepository.runIngestionScript(scriptArguments);
        } catch (IOException ioException) {
            logger.error("Could not stage the quiz request", ioException);
            throw new IngestException(HttpStatus.INTERNAL_SERVER_ERROR, "The quiz request could not be processed");
        } finally {
            IngestInputs.deleteRecursivelyQuietly(stagingDirectory);
        }
    }

    private static List<String> cleanAvoidedQuestions(List<String> avoidedQuestionValues) {
        List<String> cleanedQuestions = new ArrayList<>();
        if (avoidedQuestionValues == null) {
            return cleanedQuestions;
        }
        for (String avoidedQuestionValue : avoidedQuestionValues) {
            String cleanedQuestion = IngestInputs.cleanText(avoidedQuestionValue, MAXIMUM_AVOIDED_QUESTION_LENGTH);
            if (!cleanedQuestion.isBlank()) {
                cleanedQuestions.add(cleanedQuestion);
            }
        }
        // Only the most recent ones matter, and the file stays small.
        if (cleanedQuestions.size() > MAXIMUM_AVOIDED_QUESTIONS) {
            return new ArrayList<>(cleanedQuestions.subList(cleanedQuestions.size() - MAXIMUM_AVOIDED_QUESTIONS, cleanedQuestions.size()));
        }
        return cleanedQuestions;
    }
}
