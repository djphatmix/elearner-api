package ls.co.elearner.subject.repository;

import ls.co.elearner.subject.entity.Subject;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SubjectRepository extends JpaRepository<Subject, Long> {

    List<Subject> findByAccountIdOrderByCodeAsc(Long accountId);

    Optional<Subject> findByIdAndAccountId(Long id, Long accountId);

    boolean existsByAccountIdAndCode(Long accountId, String code);

    long countByAccountId(Long accountId);
}
