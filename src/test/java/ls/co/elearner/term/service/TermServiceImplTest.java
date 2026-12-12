package ls.co.elearner.term.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import ls.co.elearner.account.service.AccountService;
import ls.co.elearner.auth.security.AuthContext;
import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.profile.enums.Role;
import ls.co.elearner.profile.repository.ProfileRepository;
import ls.co.elearner.term.dto.CreateTermRequest;
import ls.co.elearner.term.dto.UpdateTermRequest;
import ls.co.elearner.term.entity.Term;
import ls.co.elearner.term.repository.TermRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class TermServiceImplTest {

    @Mock
    private TermRepository termRepository;

    @Mock
    private AccountService accountService;

    @Mock
    private ProfileRepository profileRepository;

    @InjectMocks
    private TermServiceImpl termService;

    @BeforeEach
    void setCaller() {
        AuthContext.set(new AuthenticatedUser(1L, 4L, "admin@test", Role.ADMIN));
    }

    @AfterEach
    void clearCaller() {
        AuthContext.clear();
    }

    @Test
    void createTerm_savesTermWhenNoOverlap() {
        LocalDate start = LocalDate.of(2025, 1, 15);
        LocalDate end = LocalDate.of(2025, 4, 11);
        LocalDateTime endDateTime = end.atTime(23, 59, 59, 999_000_000);
        when(termRepository.existsOverlapping(4L, 2025, endDateTime.toLocalDate(), start.atStartOfDay(), null)).thenReturn(false);
        when(profileRepository.findById(1L)).thenReturn(Optional.empty());
        when(termRepository.save(any(Term.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Term saved = termService.createTerm(new CreateTermRequest(4L, "Term 1", 2025, start, end));

        assertEquals("Term 1", saved.getName());
        assertEquals(2025, saved.getYear());
        assertEquals(4L, saved.getAccountId());
        assertEquals(start, saved.getStartDate());
        assertEquals(endDateTime, saved.getEndDate());
        verify(accountService).getAccount(4L);
        verify(termRepository).save(any(Term.class));
    }

    @Test
    void createTerm_setsCreatedByToCallerFullName() {
        LocalDate start = LocalDate.of(2025, 1, 15);
        Profile profile = new Profile();
        profile.setFirstName("Jane");
        profile.setLastName("Doe");
        when(profileRepository.findById(1L)).thenReturn(Optional.of(profile));
        when(termRepository.existsOverlapping(4L, 2025, start.atTime(23, 59, 59, 999_000_000).toLocalDate(), start.atStartOfDay(), null)).thenReturn(false);
        when(termRepository.save(any(Term.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Term saved = termService.createTerm(new CreateTermRequest(4L, "Term 1", 2025, start, null));

        assertEquals("Jane Doe", saved.getCreatedBy());
    }

    @Test
    void createTerm_fallsBackToEmailWhenProfileMissing() {
        LocalDate start = LocalDate.of(2025, 1, 15);
        when(profileRepository.findById(1L)).thenReturn(Optional.empty());
        when(termRepository.existsOverlapping(4L, 2025, start.atTime(23, 59, 59, 999_000_000).toLocalDate(), start.atStartOfDay(), null)).thenReturn(false);
        when(termRepository.save(any(Term.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Term saved = termService.createTerm(new CreateTermRequest(4L, "Term 1", 2025, start, null));

        assertEquals("admin@test", saved.getCreatedBy());
    }

    @Test
    void createTerm_defaultsEndDateToEndOfStartDayWhenNull() {
        LocalDate start = LocalDate.of(2025, 1, 15);
        LocalDateTime endDateTime = start.atTime(23, 59, 59, 999_000_000);
        when(termRepository.existsOverlapping(4L, 2025, endDateTime.toLocalDate(), start.atStartOfDay(), null)).thenReturn(false);
        when(termRepository.save(any(Term.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Term saved = termService.createTerm(new CreateTermRequest(4L, "Term 1", 2025, start, null));

        assertEquals(endDateTime, saved.getEndDate());
    }

    @Test
    void createTerm_throwsApiExceptionWhenOverlapping() {
        LocalDate start = LocalDate.of(2025, 3, 1);
        LocalDate end = LocalDate.of(2025, 5, 1);
        when(termRepository.existsOverlapping(4L, 2025, end, start.atStartOfDay(), null))
                .thenReturn(true);

        ApiException ex = assertThrows(ApiException.class,
                () -> termService.createTerm(new CreateTermRequest(4L, "Term 2", 2025, start, end)));
        assertEquals(HttpStatus.CONFLICT, ex.getHttpStatus());
        verify(termRepository, never()).save(any(Term.class));
    }

    @Test
    void createTerm_rejectsEndDateBeforeStartDate() {
        LocalDate start = LocalDate.of(2025, 4, 11);
        LocalDate end = LocalDate.of(2025, 1, 15);

        ApiException ex = assertThrows(ApiException.class,
                () -> termService.createTerm(new CreateTermRequest(4L, "Term 1", 2025, start, end)));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getHttpStatus());
        verify(termRepository, never()).save(any(Term.class));
    }

    @Test
    void updateTerm_updatesFieldsWhenOwnedByAccount() {
        LocalDate start = LocalDate.of(2025, 1, 15);
        LocalDate end = LocalDate.of(2025, 4, 11);
        LocalDateTime endDateTime = end.atTime(23, 59, 59, 999_000_000);
        Term existing = new Term();
        existing.setId(1L);
        existing.setAccountId(4L);
        existing.setName("Old");
        when(termRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(termRepository.existsOverlapping(4L, 2025, endDateTime.toLocalDate(), start.atStartOfDay(), 1L)).thenReturn(false);

        Term updated = termService.updateTerm(1L, new UpdateTermRequest(4L, "New", 2025, start, end));

        assertEquals("New", updated.getName());
        assertEquals(endDateTime, updated.getEndDate());
    }

    @Test
    void updateTerm_forbiddenWhenTermBelongsToAnotherAccount() {
        Term existing = new Term();
        existing.setId(1L);
        existing.setAccountId(7L);
        when(termRepository.findById(1L)).thenReturn(Optional.of(existing));

        ApiException ex = assertThrows(ApiException.class, () -> termService.updateTerm(1L,
                new UpdateTermRequest(4L, "New", 2025, LocalDate.of(2025, 1, 15), null)));
        assertEquals(HttpStatus.FORBIDDEN, ex.getHttpStatus());
    }

    @Test
    void deleteTerm_deletesWhenOwnedByAccount() {
        Term existing = new Term();
        existing.setId(1L);
        existing.setAccountId(4L);
        when(termRepository.findById(1L)).thenReturn(Optional.of(existing));

        termService.deleteTerm(1L, 4L);

        verify(termRepository).delete(existing);
    }

    @Test
    void deleteTerm_forbiddenWhenTermBelongsToAnotherAccount() {
        Term existing = new Term();
        existing.setId(1L);
        existing.setAccountId(7L);
        when(termRepository.findById(1L)).thenReturn(Optional.of(existing));

        ApiException ex = assertThrows(ApiException.class, () -> termService.deleteTerm(1L, 4L));
        assertEquals(HttpStatus.FORBIDDEN, ex.getHttpStatus());
        verify(termRepository, never()).delete(any(Term.class));
    }

    @Test
    void getTerm_returnsTermWhenFound() {
        Term term = new Term();
        term.setName("Term 1");
        when(termRepository.findById(1L)).thenReturn(Optional.of(term));

        assertEquals("Term 1", termService.getTerm(1L).getName());
    }

    @Test
    void getTerm_throwsNotFoundWhenMissing() {
        when(termRepository.findById(99L)).thenReturn(Optional.empty());

        ApiException ex = assertThrows(ApiException.class, () -> termService.getTerm(99L));
        assertEquals(HttpStatus.NOT_FOUND, ex.getHttpStatus());
    }

    @Test
    void listTerms_returnsAccountTermsWhenNoYearGiven() {
        when(termRepository.findByAccountId(eq(4L), any(Sort.class))).thenReturn(List.of(new Term(), new Term()));

        assertEquals(2, termService.listTerms(4L, null).size());
    }

    @Test
    void listTerms_filtersByAccountAndYearWhenGiven() {
        when(termRepository.findByAccountIdAndYear(eq(4L), eq(2026), any(Sort.class)))
                .thenReturn(List.of(new Term()));

        assertEquals(1, termService.listTerms(4L, 2026).size());
    }
}
