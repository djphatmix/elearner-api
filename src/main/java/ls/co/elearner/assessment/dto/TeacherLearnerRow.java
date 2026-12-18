package ls.co.elearner.assessment.dto;

import java.math.BigDecimal;

public record TeacherLearnerRow(
        Long learnerId,
        Long groupId,
        Long gradeId,
        String groupName,
        String gradeName,
        String firstName,
        String lastName,
        BigDecimal average,
        Integer position,
        int gradeSize
) {
}
