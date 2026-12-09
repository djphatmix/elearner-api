package ls.co.elearner.grade.repository;

import ls.co.elearner.grade.entity.Grade;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface GradeRepository extends JpaRepository<Grade, Long> {

    List<Grade> findByAccountIdOrderByNameAsc(Long accountId);

    Optional<Grade> findByIdAndAccountId(Long id, Long accountId);

    boolean existsByAccountIdAndName(Long accountId, String name);
}
