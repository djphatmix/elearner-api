package ls.co.elearner.academichistory.dto;

import java.time.Instant;

public record AcademicHistoryResponse(
        Long id,
        Long learnerId,
        String previousSchoolName,
        String previousSchoolAddress,
        String previousSchoolContactNumber,
        String lastGradeAttended,
        Double academicAverage,
        Instant updatedAt
) {
}
