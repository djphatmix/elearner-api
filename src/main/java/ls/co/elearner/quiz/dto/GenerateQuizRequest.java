package ls.co.elearner.quiz.dto;

import jakarta.validation.constraints.NotNull;

import java.util.List;

/** Asks the AI to draft `count` questions, not repeating any text in `avoid`. Null/blank `topic` means every topic of the subject. */
public record GenerateQuizRequest(
        @NotNull Long gradeId,
        @NotNull Long subjectId,
        String topic,
        int count,
        List<String> avoid) {
}
