package ls.co.elearner.assessment.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record LearnerProgressResponse(
        LocalDate from,
        LocalDate to,
        List<SubjectOption> subjects,
        Long subjectId,
        String subjectName,
        List<ProgressPoint> points
) {

    public record SubjectOption(Long id, String name) {
    }

    public record ProgressPoint(
            String termName,
            LocalDate termStart,
            LocalDate termEnd,
            BigDecimal learnerAverage,
            BigDecimal classAverage,
            Integer position,
            Integer classSize
    ) {
    }
}
