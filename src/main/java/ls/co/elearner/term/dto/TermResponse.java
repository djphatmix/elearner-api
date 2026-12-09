package ls.co.elearner.term.dto;

import java.time.LocalDate;

public record TermResponse(
        Long id,
        String name,
        Integer year,
        LocalDate startDate,
        LocalDate endDate
) {
}
