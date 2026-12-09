package ls.co.elearner.academichistory.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;

public record CreateAcademicHistoryRequest(
        @Size(max = 120) String previousSchoolName,
        @Size(max = 300) String previousSchoolAddress,
        @Size(max = 40) String previousSchoolContactNumber,
        @Size(max = 60) String lastGradeAttended,
        @DecimalMin("0") @DecimalMax("100") Double academicAverage
) {
}
