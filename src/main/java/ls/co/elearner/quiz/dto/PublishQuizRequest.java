package ls.co.elearner.quiz.dto;

import java.util.List;

/** Sends (or re-sends) a quiz to the chosen classes of its own grade. */
public record PublishQuizRequest(List<Long> classIds) {
}
