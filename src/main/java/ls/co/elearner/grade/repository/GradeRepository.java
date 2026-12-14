package ls.co.elearner.grade.repository;

import ls.co.elearner.grade.entity.Grade;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface GradeRepository extends JpaRepository<Grade, Long> {

    @EntityGraph(attributePaths = "groups")
    List<Grade> findByAccountIdOrderByNameAsc(Long accountId);

    @EntityGraph(attributePaths = "groups")
    Optional<Grade> findByIdAndAccountId(Long id, Long accountId);

    @Override
    @EntityGraph(attributePaths = "groups")
    Optional<Grade> findById(Long id);

    boolean existsByAccountIdAndName(Long accountId, String name);

    long countByAccountId(Long accountId);
}
