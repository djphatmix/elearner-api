package ls.co.elearner.term.mapper;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import ls.co.elearner.term.dto.CreateTermRequest;
import ls.co.elearner.term.dto.TermResponse;
import ls.co.elearner.term.entity.Term;

public final class TermMapper {

    private TermMapper() {
    }

    public static TermResponse toResponse(Term term) {
        return new TermResponse(
                term.getId(), term.getAccountId(), term.getName(), term.getYear(),
                term.getStartDate(), term.getEndDate(), term.getCreatedAt(), term.getCreatedBy());
    }

    public static Term toEntity(CreateTermRequest request, LocalDateTime endDateTime, String createdBy) {
        return toEntity(request.accountId(), request.name(), request.year(), request.startDate(), endDateTime,
                createdBy);
    }

    public static Term toEntity(Long accountId, String name, Integer year, LocalDate startDate,
                                LocalDateTime endDate, String createdBy) {
        Instant now = Instant.now();
        Term term = new Term();
        term.setAccountId(accountId);
        term.setName(name);
        term.setYear(year);
        term.setStartDate(startDate);
        term.setEndDate(endDate);
        term.setCreatedAt(now);
        term.setUpdatedAt(now);
        term.setCreatedBy(createdBy);
        return term;
    }
}
