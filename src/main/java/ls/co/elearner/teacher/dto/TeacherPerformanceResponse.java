package ls.co.elearner.teacher.dto;

import java.math.BigDecimal;
import java.util.List;

public record TeacherPerformanceResponse(
        Long teacherId,
        List<ClassPerformance> classes
) {

    public record ClassPerformance(
            Long classId,
            String classLabel,
            Long subjectId,
            String subjectName,
            List<TermPerformance> terms
    ) {
    }

    public record TermPerformance(
            Long termId,
            String termName,
            Integer year,
            int learnerCount,
            int passed,
            int failed,
            BigDecimal average,
            BigDecimal median,
            BigDecimal highestAssessment,
            BigDecimal lowestAssessment,
            BigDecimal highestOverall,
            BigDecimal lowestOverall
    ) {
    }
}
