package ls.co.elearner.quiz.dto;

import java.time.Instant;
import java.util.List;

/** Where a quiz has been sent: the classes, when and by whom. Null on a {@code QuizRowResponse} while a draft. */
public record QuizPublicationInfoResponse(
        List<Long> classIds,
        /** The classes' own names, in grade then class name order. */
        List<String> classLabels,
        Instant publishedAt,
        String publishedByName) {
}
