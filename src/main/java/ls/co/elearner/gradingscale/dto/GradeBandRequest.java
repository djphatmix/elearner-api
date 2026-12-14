package ls.co.elearner.gradingscale.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record GradeBandRequest(
        @NotNull @Size(min = 1, max = 3) String letter,
        @NotNull @Min(0) @Max(100) Integer minPercent
) {
}
