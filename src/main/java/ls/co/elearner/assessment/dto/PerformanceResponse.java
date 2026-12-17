package ls.co.elearner.assessment.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record PerformanceResponse(
        Map<String, BigDecimal> weighting,
        boolean usingDefaultWeighting,
        Map<String, CountDto> counts,
        List<PerformanceRowDto> learners,
        PerformanceRowDto classAverage
) {

    public record CountDto(int total, int marked) {
    }

    public record PerformanceRowDto(
            Long learnerId,
            String firstName,
            String lastName,
            BigDecimal assignments,
            BigDecimal tests,
            BigDecimal exams,
            BigDecimal quizzes,
            BigDecimal average
    ) {
    }
}
