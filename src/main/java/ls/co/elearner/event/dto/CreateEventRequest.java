package ls.co.elearner.event.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import ls.co.elearner.event.enums.EventCategory;

public record CreateEventRequest(
        @NotNull Long accountId,
        @NotBlank @Size(max = 120) String title,
        @NotNull EventCategory category,
        @NotNull LocalDate startDate,
        LocalDate endDate,
        @Size(max = 1000) String description
) {
}
