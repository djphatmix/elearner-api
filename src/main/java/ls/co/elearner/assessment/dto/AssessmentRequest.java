package ls.co.elearner.assessment.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record AssessmentRequest(
        @NotNull Long subjectId,
        @NotBlank String kind,
        String category,
        @NotBlank @Size(max = 500) String title,
        @Size(max = 2000) String description,
        LocalDate assignedDate,
        @NotNull LocalDate dueDate,
        @NotNull @DecimalMin(value = "0", inclusive = false) @DecimalMax("1000") BigDecimal maxScore
) {
}
