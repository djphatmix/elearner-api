package ls.co.elearner.quiz.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/** Saves an approved quiz for a grade, subject and topic the teacher teaches. */
public record SaveQuizRequest(
        @NotNull Long gradeId,
        @NotNull Long subjectId,
        @NotBlank String topic,
        List<QuizQuestionData> questions) {
}
