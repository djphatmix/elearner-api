package ls.co.elearner.request.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import ls.co.elearner.request.entity.AccountRequest;
import ls.co.elearner.request.enums.RequestStatus;

import java.util.Optional;

public interface AccountRequestRepository extends JpaRepository<AccountRequest, Long> {

    @EntityGraph(attributePaths = {"account", "targetProfile", "learner"})
    Page<AccountRequest> findByAccountIdAndStatus(Long accountId, RequestStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"account", "targetProfile", "learner"})
    Optional<AccountRequest> findWithDetailsById(Long id);
}
