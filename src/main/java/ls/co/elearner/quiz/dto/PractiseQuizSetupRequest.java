package ls.co.elearner.quiz.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record PractiseQuizSetupRequest(
        @NotNull String difficulty,
        @NotNull Long subjectId,
        @NotEmpty List<String> topics,
        @NotNull Integer questionCount) {
}
