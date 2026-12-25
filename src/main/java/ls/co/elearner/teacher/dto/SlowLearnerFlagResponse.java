package ls.co.elearner.teacher.dto;

import java.math.BigDecimal;

public record SlowLearnerFlagResponse(
        Long learnerId,
        String firstName,
        String lastName,
        String groupName,
        Long subjectId,
        String subjectName,
        BigDecimal learnerAverage,
        BigDecimal classAverage
) {
}
