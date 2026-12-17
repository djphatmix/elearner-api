package ls.co.elearner.assessment.dto;

import java.math.BigDecimal;
import java.util.List;

public record LearnerOverviewRow(
        Long learnerId,
        Long groupId,
        Long gradeId,
        String groupName,
        String gradeName,
        String firstName,
        String lastName,
        List<SubjectAverage> subjects,
        BigDecimal overallAverage,
        Integer position,
        Integer classSize
) {

    public record SubjectAverage(Long subjectId, String subjectName, BigDecimal average) {
    }
}
