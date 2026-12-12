package ls.co.elearner.term.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record TermResponse(
        Long id,
        Long accountId,
        String name,
        Integer year,
        LocalDate startDate,
        LocalDateTime endDate
) {
}
