package ls.co.elearner.period.service;

import java.util.List;
import ls.co.elearner.account.service.AccountService;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.period.dto.CreatePeriodRequest;
import ls.co.elearner.period.dto.UpdatePeriodRequest;
import ls.co.elearner.period.entity.Period;
import ls.co.elearner.period.mapper.PeriodMapper;
import ls.co.elearner.period.repository.PeriodRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PeriodServiceImpl implements PeriodService {

    private final PeriodRepository periodRepository;
    private final AccountService accountService;

    public PeriodServiceImpl(PeriodRepository periodRepository, AccountService accountService) {
        this.periodRepository = periodRepository;
        this.accountService = accountService;
    }

    @Override
    @Transactional
    public Period createPeriod(CreatePeriodRequest request) {
        accountService.getAccount(request.accountId());
        if (!request.endTime().isAfter(request.startTime())) {
            throw new ApiException("Period end time must be after start time", HttpStatus.BAD_REQUEST);
        }
        if (periodRepository.existsOverlapping(request.accountId(), request.startTime(), request.endTime())) {
            throw new ApiException("Period times overlap with an existing period", HttpStatus.CONFLICT);
        }
        return periodRepository.save(PeriodMapper.toEntity(request));
    }

    @Override
    @Transactional(readOnly = true)
    public Period getPeriod(Long id) {
        return periodRepository.findById(id)
                .orElseThrow(() -> new ApiException("Period not found", HttpStatus.NOT_FOUND));
    }

    @Override
    @Transactional
    public Period updatePeriod(Long id, UpdatePeriodRequest request) {
        Period period = getPeriod(id);
        if (!period.getAccountId().equals(request.accountId())) {
            throw new ApiException("Period not found", HttpStatus.NOT_FOUND);
        }
        if (!request.endTime().isAfter(request.startTime())) {
            throw new ApiException("Period end time must be after start time", HttpStatus.BAD_REQUEST);
        }
        if (periodRepository.existsOverlappingExcludingId(
                request.accountId(), id, request.startTime(), request.endTime())) {
            throw new ApiException("Period times overlap with an existing period", HttpStatus.CONFLICT);
        }
        PeriodMapper.applyUpdate(period, request);
        return periodRepository.save(period);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Period> listPeriods(Long accountId) {
        return periodRepository.findByAccountId(accountId, Sort.by("startTime"));
    }

    @Override
    @Transactional
    public void deletePeriod(Long id, Long accountId) {
        Period period = getPeriod(id);
        if (!period.getAccountId().equals(accountId)) {
            throw new ApiException("Period not found", HttpStatus.NOT_FOUND);
        }
        periodRepository.delete(period);
    }
}
