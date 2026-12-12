package ls.co.elearner.term.service;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import ls.co.elearner.account.service.AccountService;
import ls.co.elearner.auth.security.AuthContext;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.term.dto.CreateTermRequest;
import ls.co.elearner.term.dto.UpdateTermRequest;
import ls.co.elearner.term.entity.Term;
import ls.co.elearner.term.mapper.TermMapper;
import ls.co.elearner.term.repository.TermRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TermServiceImpl implements TermService {

    private static final LocalTime END_OF_DAY = LocalTime.of(23, 59, 59, 999_000_000);

    private final TermRepository termRepository;
    private final AccountService accountService;

    public TermServiceImpl(TermRepository termRepository, AccountService accountService) {
        this.termRepository = termRepository;
        this.accountService = accountService;
    }

    @Override
    @Transactional
    public Term createTerm(CreateTermRequest request) {
        accountService.getAccount(request.accountId());
        LocalDateTime endDateTime = resolveEnd(request.startDate(), request.endDate());
        assertNoOverlap(request.accountId(), request.year(), request.startDate(), endDateTime, null);
        String createdBy = AuthContext.get().emailAddress();
        return termRepository.save(TermMapper.toEntity(request, endDateTime, createdBy));
    }

    @Override
    @Transactional(readOnly = true)
    public Term getTerm(Long id) {
        return termRepository.findById(id)
                .orElseThrow(() -> new ApiException("Term not found", HttpStatus.NOT_FOUND));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Term> listTerms(Long accountId, Integer year) {
        accountService.getAccount(accountId);
        if (year == null) {
            return termRepository.findByAccountId(accountId, Sort.by("startDate"));
        }
        return termRepository.findByAccountIdAndYear(accountId, year, Sort.by("startDate"));
    }

    @Override
    @Transactional
    public Term updateTerm(Long id, UpdateTermRequest request) {
        Term term = getTerm(id);
        accountService.getAccount(request.accountId());
        if (!term.getAccountId().equals(request.accountId())) {
            throw new ApiException("Term does not belong to this account", HttpStatus.FORBIDDEN);
        }
        LocalDateTime endDateTime = resolveEnd(request.startDate(), request.endDate());
        assertNoOverlap(request.accountId(), request.year(), request.startDate(), endDateTime, id);
        term.setName(request.name());
        term.setYear(request.year());
        term.setStartDate(request.startDate());
        term.setEndDate(endDateTime);
        return term;
    }

    @Override
    @Transactional
    public void deleteTerm(Long id, Long accountId) {
        Term term = getTerm(id);
        accountService.getAccount(accountId);
        if (!term.getAccountId().equals(accountId)) {
            throw new ApiException("Term does not belong to this account", HttpStatus.FORBIDDEN);
        }
        termRepository.delete(term);
    }

    private LocalDateTime resolveEnd(java.time.LocalDate startDate, java.time.LocalDate endDate) {
        LocalDateTime endDateTime = endDate != null
                ? endDate.atTime(END_OF_DAY)
                : startDate.atTime(END_OF_DAY);
        if (endDateTime.isBefore(startDate.atStartOfDay())) {
            throw new ApiException("Term end date cannot be before start date", HttpStatus.BAD_REQUEST);
        }
        return endDateTime;
    }

    private void assertNoOverlap(Long accountId, Integer year, java.time.LocalDate startDate,
                                 LocalDateTime endDateTime, Long excludeId) {
        if (termRepository.existsOverlapping(accountId, year, endDateTime.toLocalDate(),
                startDate.atStartOfDay(), excludeId)) {
            throw new ApiException("Term dates overlap with an existing term", HttpStatus.CONFLICT);
        }
    }
}
