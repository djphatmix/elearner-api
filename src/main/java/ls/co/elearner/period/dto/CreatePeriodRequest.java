package ls.co.elearner.period.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalTime;
import ls.co.elearner.period.entity.PeriodType;

public record CreatePeriodRequest(
        @NotNull Long accountId,
        @NotBlank @Size(max = 50) String name,
        @NotNull PeriodType periodType,
        @NotNull LocalTime startTime,
        @NotNull LocalTime endTime
) {
}
