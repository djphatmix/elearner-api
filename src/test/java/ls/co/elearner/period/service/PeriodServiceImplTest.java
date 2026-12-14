package ls.co.elearner.period.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import ls.co.elearner.account.service.AccountService;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.period.dto.CreatePeriodRequest;
import ls.co.elearner.period.dto.UpdatePeriodRequest;
import ls.co.elearner.period.entity.Period;
import ls.co.elearner.period.entity.PeriodType;
import ls.co.elearner.period.repository.PeriodRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class PeriodServiceImplTest {

    private static final Long ACCOUNT_ID = 1L;

    @Mock
    private PeriodRepository periodRepository;

    @Mock
    private AccountService accountService;

    @InjectMocks
    private PeriodServiceImpl periodService;

    @Test
    void createPeriod_savesPeriodWhenNoOverlap() {
        LocalTime start = LocalTime.of(8, 0);
        LocalTime end = LocalTime.of(8, 45);
        when(periodRepository.existsOverlapping(ACCOUNT_ID, start, end)).thenReturn(false);
        when(periodRepository.save(any(Period.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Period saved = periodService.createPeriod(
                new CreatePeriodRequest(ACCOUNT_ID, "Period 1", PeriodType.LESSON, start, end));

        assertEquals(ACCOUNT_ID, saved.getAccountId());
        assertEquals("Period 1", saved.getName());
        assertEquals(PeriodType.LESSON, saved.getPeriodType());
        assertEquals(start, saved.getStartTime());
        assertEquals(end, saved.getEndTime());
        verify(periodRepository).save(any(Period.class));
    }

    @Test
    void createPeriod_throwsWhenEndNotAfterStart() {
        LocalTime start = LocalTime.of(9, 0);
        LocalTime end = LocalTime.of(8, 0);

        ApiException ex = assertThrows(ApiException.class,
                () -> periodService.createPeriod(
                        new CreatePeriodRequest(ACCOUNT_ID, "Period 1", PeriodType.LESSON, start, end)));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getHttpStatus());
        verify(periodRepository, never()).save(any(Period.class));
    }

    @Test
    void createPeriod_throwsConflictWhenOverlapping() {
        LocalTime start = LocalTime.of(8, 30);
        LocalTime end = LocalTime.of(9, 15);
        when(periodRepository.existsOverlapping(ACCOUNT_ID, start, end)).thenReturn(true);

        ApiException ex = assertThrows(ApiException.class,
                () -> periodService.createPeriod(
                        new CreatePeriodRequest(ACCOUNT_ID, "Period 2", PeriodType.LESSON, start, end)));
        assertEquals(HttpStatus.CONFLICT, ex.getHttpStatus());
        verify(periodRepository, never()).save(any(Period.class));
    }

    @Test
    void getPeriod_throwsNotFoundWhenMissing() {
        when(periodRepository.findById(99L)).thenReturn(Optional.empty());

        ApiException ex = assertThrows(ApiException.class, () -> periodService.getPeriod(99L));
        assertEquals(HttpStatus.NOT_FOUND, ex.getHttpStatus());
    }

    @Test
    void updatePeriod_appliesChangesWhenAccountMatches() {
        Period existing = buildPeriod(5L, ACCOUNT_ID);
        LocalTime start = LocalTime.of(10, 0);
        LocalTime end = LocalTime.of(10, 45);
        when(periodRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(periodRepository.existsOverlappingExcludingId(ACCOUNT_ID, 5L, start, end)).thenReturn(false);
        when(periodRepository.save(existing)).thenReturn(existing);

        Period updated = periodService.updatePeriod(5L,
                new UpdatePeriodRequest(ACCOUNT_ID, "Break", PeriodType.BREAK, start, end));

        assertEquals("Break", updated.getName());
        assertEquals(PeriodType.BREAK, updated.getPeriodType());
        assertEquals(start, updated.getStartTime());
        assertEquals(end, updated.getEndTime());
    }

    @Test
    void updatePeriod_throwsNotFoundWhenAccountDoesNotMatch() {
        Period existing = buildPeriod(5L, ACCOUNT_ID);
        when(periodRepository.findById(5L)).thenReturn(Optional.of(existing));

        ApiException ex = assertThrows(ApiException.class,
                () -> periodService.updatePeriod(5L, new UpdatePeriodRequest(
                        2L, "Lunch", PeriodType.LUNCH, LocalTime.of(12, 0), LocalTime.of(13, 0))));
        assertEquals(HttpStatus.NOT_FOUND, ex.getHttpStatus());
        verify(periodRepository, never()).save(any(Period.class));
    }

    @Test
    void updatePeriod_throwsConflictWhenOverlappingOtherPeriod() {
        Period existing = buildPeriod(5L, ACCOUNT_ID);
        LocalTime start = LocalTime.of(10, 0);
        LocalTime end = LocalTime.of(10, 45);
        when(periodRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(periodRepository.existsOverlappingExcludingId(ACCOUNT_ID, 5L, start, end)).thenReturn(true);

        ApiException ex = assertThrows(ApiException.class,
                () -> periodService.updatePeriod(5L,
                        new UpdatePeriodRequest(ACCOUNT_ID, "Lesson", PeriodType.LESSON, start, end)));
        assertEquals(HttpStatus.CONFLICT, ex.getHttpStatus());
        verify(periodRepository, never()).save(any(Period.class));
    }

    @Test
    void deletePeriod_removesPeriodWhenAccountMatches() {
        Period existing = buildPeriod(5L, ACCOUNT_ID);
        when(periodRepository.findById(5L)).thenReturn(Optional.of(existing));

        periodService.deletePeriod(5L, ACCOUNT_ID);

        verify(periodRepository).delete(existing);
    }

    @Test
    void deletePeriod_throwsNotFoundWhenAccountDoesNotMatch() {
        Period existing = buildPeriod(5L, ACCOUNT_ID);
        when(periodRepository.findById(5L)).thenReturn(Optional.of(existing));

        ApiException ex = assertThrows(ApiException.class, () -> periodService.deletePeriod(5L, 2L));
        assertEquals(HttpStatus.NOT_FOUND, ex.getHttpStatus());
        verify(periodRepository, never()).delete(any(Period.class));
    }

    @Test
    void listPeriods_queriesByAccountIdSortedByStartTime() {
        List<Period> periods = List.of(buildPeriod(1L, ACCOUNT_ID));
        when(periodRepository.findByAccountId(anyLong(), any(Sort.class))).thenReturn(periods);

        List<Period> result = periodService.listPeriods(ACCOUNT_ID);

        assertEquals(1, result.size());
        verify(periodRepository).findByAccountId(ACCOUNT_ID, Sort.by("startTime"));
    }

    private static Period buildPeriod(Long id, Long accountId) {
        Period period = new Period();
        period.setId(id);
        period.setAccountId(accountId);
        period.setName("Period 1");
        period.setPeriodType(PeriodType.LESSON);
        period.setStartTime(LocalTime.of(8, 0));
        period.setEndTime(LocalTime.of(8, 45));
        return period;
    }
}
