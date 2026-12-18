package ls.co.elearner.quiz.dto;

import jakarta.validation.constraints.NotNull;

import java.util.List;

/** What the learner's screen sends to save where they are. One entry per question. */
public record AttemptProgressRequest(
        int currentIndex,
        @NotNull List<Integer> answers,
        @NotNull List<Long> durationsMs) {
}
