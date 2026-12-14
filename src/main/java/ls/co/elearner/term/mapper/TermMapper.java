package ls.co.elearner.term.mapper;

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

    public static Term toEntity(CreateTermRequest request, LocalDateTime endDateTime) {
        Term term = new Term();
        term.setAccountId(request.accountId());
        term.setName(request.name());
        term.setYear(request.year());
        term.setStartDate(request.startDate());
        term.setEndDate(endDateTime);
        return term;
    }
}
