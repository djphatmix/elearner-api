package ls.co.elearner.learner.repository;

import jakarta.persistence.LockModeType;
import ls.co.elearner.learner.entity.Learner;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface LearnerRepository extends JpaRepository<Learner, Long> {

    @EntityGraph(attributePaths = {"profile", "profile.account", "group", "group.grade"})
    Optional<Learner> findByProfileId(Long profileId);

    @Override
    @EntityGraph(attributePaths = {"profile", "profile.account", "group", "group.grade"})
    Optional<Learner> findById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT l FROM Learner l WHERE l.id = :id")
    Optional<Learner> findByIdForUpdate(@Param("id") Long id);

    boolean existsByStudentNumber(String studentNumber);

    @EntityGraph(attributePaths = {"profile", "profile.account", "group", "group.grade"})
    Page<Learner> findByProfileAccountId(Long accountId, Pageable pageable);

    @EntityGraph(attributePaths = {"profile", "profile.account", "group", "group.grade"})
    Page<Learner> findByProfileAccountIdAndGroupIsNull(Long accountId, Pageable pageable);

    @EntityGraph(attributePaths = {"profile", "profile.account", "group", "group.grade"})
    Page<Learner> findByProfileAccountIdAndGroupId(Long accountId, Long groupId, Pageable pageable);

    @EntityGraph(attributePaths = {"profile", "profile.account", "group", "group.grade"})
    Page<Learner> findByProfileAccountIdAndGroupGradeId(Long accountId, Long gradeId, Pageable pageable);

    @EntityGraph(attributePaths = {"profile", "profile.account", "group", "group.grade"})
    List<Learner> findByProfileAccountId(Long accountId);

    @EntityGraph(attributePaths = {"profile", "profile.account", "group", "group.grade"})
    List<Learner> findByGroupIdOrderByProfileFirstNameAscProfileLastNameAsc(Long groupId);

    boolean existsByGroupId(Long groupId);

    long countByProfileAccountIdAndGroupGradeId(Long accountId, Long gradeId);

    long countByProfileAccountIdAndGroupIsNull(Long accountId);

    long countByProfileAccountId(Long accountId);

    @Query("SELECT l.group.id AS groupId, COUNT(l) AS total FROM Learner l " +
            "WHERE l.group.id IN :groupIds GROUP BY l.group.id")
    List<GroupLearnerCount> countByGroupIdIn(@Param("groupIds") List<Long> groupIds);

    interface GroupLearnerCount {
        Long getGroupId();
        long getTotal();
    }

}
