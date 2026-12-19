package ls.co.elearner.request.service;

import ls.co.elearner.account.entity.Account;
import ls.co.elearner.auth.security.AuthContext;
import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.learner.entity.Learner;
import ls.co.elearner.parentlearner.service.ParentLearnerService;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.profile.enums.Role;
import ls.co.elearner.request.dto.RequestResponse;
import ls.co.elearner.request.entity.AccountRequest;
import ls.co.elearner.request.enums.RequestKind;
import ls.co.elearner.request.enums.RequestStatus;
import ls.co.elearner.request.repository.AccountRequestRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RequestServiceImplTest {

    private static final Long ADMIN_PROFILE_ID = 10L;
    private static final Long ACCOUNT_ID = 1L;
    private static final Long OTHER_ACCOUNT_ID = 2L;
    private static final Long REQUEST_ID = 100L;
    private static final Long LEARNER_ID = 50L;
    private static final Long TARGET_PROFILE_ID = 20L;

    @Mock
    private AccountRequestRepository accountRequestRepository;

    @Mock
    private ParentLearnerService parentLearnerService;

    @InjectMocks
    private RequestServiceImpl requestService;

    private AuthenticatedUser admin;

    @BeforeEach
    void setUp() {
        admin = new AuthenticatedUser(ADMIN_PROFILE_ID, ACCOUNT_ID, "admin@school.test", Role.ADMIN);
        AuthContext.set(admin);
    }

    @AfterEach
    void tearDown() {
        AuthContext.clear();
    }

    @Test
    void listPendingReturnsMappedPageForSchoolAdmin() {
        AccountRequest request = pendingRequest(RequestKind.PASSWORD_RESET);
        Page<AccountRequest> page = new PageImpl<>(List.of(request));
        when(accountRequestRepository.findByAccountIdAndStatus(eq(ACCOUNT_ID), eq(RequestStatus.PENDING), any(Pageable.class)))
                .thenReturn(page);

        Page<RequestResponse> result = requestService.listPending(admin, 0, 20);

        assertEquals(1, result.getTotalElements());
        assertEquals(REQUEST_ID, result.getContent().get(0).id());
        assertEquals(RequestKind.PASSWORD_RESET, result.getContent().get(0).kind());
    }

    @Test
    void listPendingClampsNegativePageAndOversizedPageSize() {
        when(accountRequestRepository.findByAccountIdAndStatus(anyLong(), any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        requestService.listPending(admin, -5, 500);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(accountRequestRepository).findByAccountIdAndStatus(eq(ACCOUNT_ID), eq(RequestStatus.PENDING), captor.capture());
        assertEquals(0, captor.getValue().getPageNumber());
        assertEquals(100, captor.getValue().getPageSize());
    }

    @Test
    void listPendingClampsZeroPageSizeToOne() {
        when(accountRequestRepository.findByAccountIdAndStatus(anyLong(), any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        requestService.listPending(admin, 0, 0);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(accountRequestRepository).findByAccountIdAndStatus(eq(ACCOUNT_ID), eq(RequestStatus.PENDING), captor.capture());
        assertEquals(1, captor.getValue().getPageSize());
    }

    @Test
    void listPendingRejectsSuperAdmin() {
        AuthContext.set(new AuthenticatedUser(1L, null, "root@elearner.test", Role.SUPER_ADMIN));

        ApiException ex = assertThrows(ApiException.class, () -> requestService.listPending(AuthContext.get(), 0, 20));

        assertEquals(HttpStatus.FORBIDDEN, ex.getHttpStatus());
        verify(accountRequestRepository, never()).findByAccountIdAndStatus(any(), any(), any());
    }

    @Test
    void listPendingRejectsTeacher() {
        AuthenticatedUser teacher = new AuthenticatedUser(30L, ACCOUNT_ID, "teacher@school.test", Role.TEACHER);

        ApiException ex = assertThrows(ApiException.class, () -> requestService.listPending(teacher, 0, 20));

        assertEquals(HttpStatus.FORBIDDEN, ex.getHttpStatus());
    }

    @Test
    void getReturnsRequestOwnedByAdminAccount() {
        when(accountRequestRepository.findWithDetailsById(REQUEST_ID))
                .thenReturn(Optional.of(pendingRequest(RequestKind.ACCOUNT_CREATION)));

        RequestResponse result = requestService.get(admin, REQUEST_ID);

        assertEquals(REQUEST_ID, result.id());
        assertEquals(RequestStatus.PENDING, result.status());
    }

    @Test
    void getThrowsNotFoundForRequestOfAnotherSchool() {
        AccountRequest foreign = pendingRequest(RequestKind.PASSWORD_RESET);
        foreign.setAccount(accountWithId(OTHER_ACCOUNT_ID));
        when(accountRequestRepository.findWithDetailsById(REQUEST_ID)).thenReturn(Optional.of(foreign));

        ApiException ex = assertThrows(ApiException.class, () -> requestService.get(admin, REQUEST_ID));

        assertEquals(HttpStatus.NOT_FOUND, ex.getHttpStatus());
    }

    @Test
    void getThrowsNotFoundForMissingRequest() {
        when(accountRequestRepository.findWithDetailsById(REQUEST_ID)).thenReturn(Optional.empty());

        ApiException ex = assertThrows(ApiException.class, () -> requestService.get(admin, REQUEST_ID));

        assertEquals(HttpStatus.NOT_FOUND, ex.getHttpStatus());
    }

    @Test
    void completeMarksPendingRequestCompletedWithResolvedAt() {
        AccountRequest request = pendingRequest(RequestKind.PASSWORD_RESET);
        when(accountRequestRepository.findWithDetailsById(REQUEST_ID)).thenReturn(Optional.of(request));

        RequestResponse result = requestService.complete(admin, REQUEST_ID);

        assertEquals(RequestStatus.COMPLETED, result.status());
        assertNotNull(result.resolvedAt());
        assertNull(result.rejectionReason());
    }

    @Test
    void completeLinkParentDelegatesToParentLearnerService() {
        AccountRequest request = pendingRequest(RequestKind.LINK_PARENT);
        when(accountRequestRepository.findWithDetailsById(REQUEST_ID)).thenReturn(Optional.of(request));

        requestService.complete(admin, REQUEST_ID);

        verify(parentLearnerService).linkChild(TARGET_PROFILE_ID, LEARNER_ID);
        verify(parentLearnerService, never()).unlinkChild(any(), any());
    }

    @Test
    void completeUnlinkParentDelegatesToParentLearnerService() {
        AccountRequest request = pendingRequest(RequestKind.UNLINK_PARENT);
        when(accountRequestRepository.findWithDetailsById(REQUEST_ID)).thenReturn(Optional.of(request));

        requestService.complete(admin, REQUEST_ID);

        verify(parentLearnerService).unlinkChild(TARGET_PROFILE_ID, LEARNER_ID);
        verify(parentLearnerService, never()).linkChild(any(), any());
    }

    @Test
    void completeAccountCreationDoesNotTouchParentLinks() {
        AccountRequest request = pendingRequest(RequestKind.ACCOUNT_CREATION);
        when(accountRequestRepository.findWithDetailsById(REQUEST_ID)).thenReturn(Optional.of(request));

        requestService.complete(admin, REQUEST_ID);

        verify(parentLearnerService, never()).linkChild(any(), any());
        verify(parentLearnerService, never()).unlinkChild(any(), any());
    }

    @Test
    void completeRejectsAlreadyResolvedRequest() {
        AccountRequest request = pendingRequest(RequestKind.PASSWORD_RESET);
        request.setStatus(RequestStatus.REJECTED);
        when(accountRequestRepository.findWithDetailsById(REQUEST_ID)).thenReturn(Optional.of(request));

        ApiException ex = assertThrows(ApiException.class, () -> requestService.complete(admin, REQUEST_ID));

        assertEquals(HttpStatus.CONFLICT, ex.getHttpStatus());
    }

    @Test
    void rejectStoresReasonAndResolvesRequest() {
        AccountRequest request = pendingRequest(RequestKind.PASSWORD_RESET);
        when(accountRequestRepository.findWithDetailsById(REQUEST_ID)).thenReturn(Optional.of(request));

        RequestResponse result = requestService.reject(admin, REQUEST_ID, "Identity not verified");

        assertEquals(RequestStatus.REJECTED, result.status());
        assertEquals("Identity not verified", result.rejectionReason());
        assertNotNull(result.resolvedAt());
        assertFalse(result.resolvedAt().isBefore(result.requestedAt()));
    }

    @Test
    void rejectDoesNotApplyParentLinkChange() {
        AccountRequest request = pendingRequest(RequestKind.LINK_PARENT);
        when(accountRequestRepository.findWithDetailsById(REQUEST_ID)).thenReturn(Optional.of(request));

        requestService.reject(admin, REQUEST_ID, "Not a guardian");

        verify(parentLearnerService, never()).linkChild(any(), any());
    }

    @Test
    void rejectRejectsAlreadyResolvedRequest() {
        AccountRequest request = pendingRequest(RequestKind.PASSWORD_RESET);
        request.setStatus(RequestStatus.COMPLETED);
        when(accountRequestRepository.findWithDetailsById(REQUEST_ID)).thenReturn(Optional.of(request));

        ApiException ex = assertThrows(ApiException.class,
                () -> requestService.reject(admin, REQUEST_ID, "Too late"));

        assertEquals(HttpStatus.CONFLICT, ex.getHttpStatus());
    }

    private AccountRequest pendingRequest(RequestKind kind) {
        AccountRequest request = new AccountRequest();
        request.setId(REQUEST_ID);
        request.setAccount(accountWithId(ACCOUNT_ID));
        request.setKind(kind);
        request.setStatus(RequestStatus.PENDING);
        request.setRequesterName("Jane Doe");
        request.setRequesterLogin("jane@example.test");
        request.setRole(Role.PARENT);
        request.setRequestedAt(Instant.now());
        Profile targetProfile = new Profile();
        targetProfile.setId(TARGET_PROFILE_ID);
        request.setTargetProfile(targetProfile);
        Learner learner = new Learner();
        learner.setId(LEARNER_ID);
        Profile learnerProfile = new Profile();
        learnerProfile.setFirstName("Thabo");
        learnerProfile.setLastName("Mokoena");
        learner.setProfile(learnerProfile);
        request.setLearner(learner);
        return request;
    }

    private Account accountWithId(Long id) {
        Account account = new Account();
        account.setId(id);
        return account;
    }
}
