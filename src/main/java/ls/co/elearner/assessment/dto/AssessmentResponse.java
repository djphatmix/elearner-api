package ls.co.elearner.assessment.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record AssessmentResponse(
        Long id,
        Long groupId,
        Long subjectId,
        String subjectName,
        String kind,
        String category,
        String title,
        String description,
        LocalDate assignedDate,
        LocalDate dueDate,
        BigDecimal maxScore,
        int markedCount,
        int learnerCount,
        BigDecimal averagePercent
) {
}
