package ls.co.elearner.grade.repository;

import ls.co.elearner.grade.entity.Group;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface GroupRepository extends JpaRepository<Group, Long> {

    List<Group> findByGradeIdOrderByNameAsc(Long gradeId);

    @EntityGraph(attributePaths = "grade")
    List<Group> findByGradeAccountIdOrderByGradeNameAscNameAsc(Long accountId);

    Optional<Group> findByIdAndGradeId(Long id, Long gradeId);

    Optional<Group> findByIdAndGradeAccountId(Long id, Long accountId);

    boolean existsByGradeIdAndName(Long gradeId, String name);

    long countByGradeAccountId(Long accountId);
}
