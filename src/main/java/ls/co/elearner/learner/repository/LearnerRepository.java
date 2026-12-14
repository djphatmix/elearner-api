package ls.co.elearner.learner.repository;

import ls.co.elearner.learner.entity.Learner;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LearnerRepository extends JpaRepository<Learner, Long> {

    Optional<Learner> findByProfileId(Long profileId);

    @EntityGraph(attributePaths = {"profile", "profile.account", "group", "group.grade"})
    Page<Learner> findByProfileAccountId(Long accountId, Pageable pageable);

    @EntityGraph(attributePaths = {"profile", "profile.account", "group", "group.grade"})
    Page<Learner> findByProfileAccountIdAndGroupIsNull(Long accountId, Pageable pageable);

    @EntityGraph(attributePaths = {"profile", "profile.account", "group", "group.grade"})
    Page<Learner> findByProfileAccountIdAndGroupId(Long accountId, Long groupId, Pageable pageable);

    @EntityGraph(attributePaths = {"profile", "profile.account", "group", "group.grade"})
    Page<Learner> findByProfileAccountIdAndGroupGradeId(Long accountId, Long gradeId, Pageable pageable);

    boolean existsByGroupId(Long groupId);

    long countByProfileAccountIdAndGroupGradeId(Long accountId, Long gradeId);

    long countByProfileAccountIdAndGroupIsNull(Long accountId);

    long countByProfileAccountId(Long accountId);

}
