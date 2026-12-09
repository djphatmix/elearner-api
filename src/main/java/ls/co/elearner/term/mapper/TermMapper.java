package ls.co.elearner.term.mapper;

import java.time.Instant;
import java.time.LocalDate;
import ls.co.elearner.term.dto.CreateTermRequest;
import ls.co.elearner.term.dto.TermResponse;
import ls.co.elearner.term.entity.Term;

public final class TermMapper {

    private TermMapper() {
    }

    public static TermResponse toResponse(Term term) {
        return new TermResponse(
                term.getId(), term.getName(), term.getYear(), term.getStartDate(), term.getEndDate());
    }

    public static Term toEntity(CreateTermRequest request) {
        return toEntity(request.name(), request.year(), request.startDate(), request.endDate());
    }

    public static Term toEntity(String name, Integer year, LocalDate startDate, LocalDate endDate) {
        Instant now = Instant.now();
        Term term = new Term();
        term.setName(name);
        term.setYear(year);
        term.setStartDate(startDate);
        term.setEndDate(endDate);
        term.setCreatedAt(now);
        term.setUpdatedAt(now);
        return term;
    }
}
