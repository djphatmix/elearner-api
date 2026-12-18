package ls.co.elearner.quiz.dto;

import java.util.List;

public record GenerateQuizResponse(List<QuizQuestionData> questions, List<String> sources) {
}
