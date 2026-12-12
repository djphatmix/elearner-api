package ls.co.elearner.term.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record CreateTermRequest(
        @NotNull Long accountId,
        @NotBlank @Size(max = 80) String name,
        @NotNull Integer year,
        @NotNull LocalDate startDate,
        LocalDate endDate
) {
}
