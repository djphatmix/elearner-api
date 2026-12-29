package ls.co.elearner.assessment.dto;

import ls.co.elearner.learner.enums.Gender;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TeacherLearnerRow(
        Long learnerId,
        Long groupId,
        Long gradeId,
        String groupName,
        String gradeName,
        String firstName,
        String lastName,
        String studentNumber,
        Gender gender,
        LocalDate dateOfBirth,
        boolean hasMedicalConditions,
        BigDecimal average,
        Integer position,
        int gradeSize
) {
}
