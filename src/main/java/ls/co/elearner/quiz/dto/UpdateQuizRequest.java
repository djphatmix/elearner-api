package ls.co.elearner.quiz.dto;

import java.util.List;

/** Replaces a quiz's questions. */
public record UpdateQuizRequest(List<QuizQuestionData> questions) {
}
