package ls.co.elearner.request.service;

import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.request.dto.RequestResponse;
import ls.co.elearner.request.enums.RequestKind;
import ls.co.elearner.profile.enums.Role;
import ls.co.elearner.account.entity.Account;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.learner.entity.Learner;
import org.springframework.data.domain.Page;

public interface RequestService {

    Page<RequestResponse> listPending(AuthenticatedUser caller, int page, int size);

    RequestResponse get(AuthenticatedUser caller, Long requestId);

    RequestResponse complete(AuthenticatedUser caller, Long requestId);

    RequestResponse reject(AuthenticatedUser caller, Long requestId, String reason);

    void createRequest(Account account, RequestKind kind, String requesterName, String requesterLogin,
                       Role role, Profile targetProfile, Learner learner);
}
