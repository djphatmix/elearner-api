package ls.co.elearner.request.service;

import ls.co.elearner.account.entity.Account;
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
import ls.co.elearner.request.mapper.AccountRequestMapper;
import ls.co.elearner.request.repository.AccountRequestRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class RequestServiceImpl implements RequestService {

    private static final int MAX_PAGE_SIZE = 100;

    private final AccountRequestRepository accountRequestRepository;
    private final ParentLearnerService parentLearnerService;

    public RequestServiceImpl(AccountRequestRepository accountRequestRepository,
                              ParentLearnerService parentLearnerService) {
        this.accountRequestRepository = accountRequestRepository;
        this.parentLearnerService = parentLearnerService;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<RequestResponse> listPending(AuthenticatedUser caller, int page, int size) {
        Long accountId = requireSchoolAdmin(caller);
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.ASC, "requestedAt"));
        return accountRequestRepository.findByAccountIdAndStatus(accountId, RequestStatus.PENDING, pageable)
                .map(AccountRequestMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public RequestResponse get(AuthenticatedUser caller, Long requestId) {
        return AccountRequestMapper.toResponse(findOwnedRequest(caller, requestId));
    }

    @Override
    @Transactional
    public RequestResponse complete(AuthenticatedUser caller, Long requestId) {
        AccountRequest accountRequest = findOwnedPendingRequest(caller, requestId);
        applyKind(accountRequest);
        accountRequest.setStatus(RequestStatus.COMPLETED);
        accountRequest.setResolvedAt(Instant.now());
        return AccountRequestMapper.toResponse(accountRequest);
    }

    @Override
    @Transactional
    public RequestResponse reject(AuthenticatedUser caller, Long requestId, String reason) {
        AccountRequest accountRequest = findOwnedPendingRequest(caller, requestId);
        accountRequest.setStatus(RequestStatus.REJECTED);
        accountRequest.setRejectionReason(reason);
        accountRequest.setResolvedAt(Instant.now());
        return AccountRequestMapper.toResponse(accountRequest);
    }

    @Override
    @Transactional
    public void createRequest(Account account, RequestKind kind, String requesterName, String requesterLogin,
                              Role role, Profile targetProfile, Learner learner) {
        AccountRequest accountRequest = new AccountRequest();
        accountRequest.setAccount(account);
        accountRequest.setKind(kind);
        accountRequest.setRequesterName(requesterName);
        accountRequest.setRequesterLogin(requesterLogin);
        accountRequest.setRole(role);
        accountRequest.setTargetProfile(targetProfile);
        accountRequest.setLearner(learner);
        accountRequestRepository.save(accountRequest);
    }

    private void applyKind(AccountRequest accountRequest) {
        RequestKind kind = accountRequest.getKind();
        if (kind == RequestKind.LINK_PARENT) {
            parentLearnerService.linkChild(accountRequest.getTargetProfile().getId(),
                    accountRequest.getLearner().getId());
        } else if (kind == RequestKind.UNLINK_PARENT) {
            parentLearnerService.unlinkChild(accountRequest.getTargetProfile().getId(),
                    accountRequest.getLearner().getId());
        }
    }

    private AccountRequest findOwnedPendingRequest(AuthenticatedUser caller, Long requestId) {
        AccountRequest accountRequest = findOwnedRequest(caller, requestId);
        if (accountRequest.getStatus() != RequestStatus.PENDING) {
            throw new ApiException("Request has already been resolved", HttpStatus.CONFLICT);
        }
        return accountRequest;
    }

    private AccountRequest findOwnedRequest(AuthenticatedUser caller, Long requestId) {
        Long accountId = requireSchoolAdmin(caller);
        AccountRequest accountRequest = accountRequestRepository.findWithDetailsById(requestId)
                .orElseThrow(() -> new ApiException("Request not found", HttpStatus.NOT_FOUND));
        if (!accountId.equals(accountRequest.getAccount().getId())) {
            throw new ApiException("Request not found", HttpStatus.NOT_FOUND);
        }
        return accountRequest;
    }

    private Long requireSchoolAdmin(AuthenticatedUser caller) {
        if (caller == null || caller.role() != Role.ADMIN || caller.accountId() == null) {
            throw new ApiException("Only school administrators can manage requests", HttpStatus.FORBIDDEN);
        }
        return caller.accountId();
    }
}
