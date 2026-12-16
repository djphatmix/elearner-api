package ls.co.elearner.teacher.repository;

import ls.co.elearner.teacher.entity.Teacher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TeacherRepository extends JpaRepository<Teacher, Long> {

    @Override
    @EntityGraph(attributePaths = {
            "profile", "profile.account",
            "qualifications",
            "specialities", "specialities.subject", "specialities.grades",
            "classAssignments", "classAssignments.group", "classAssignments.group.grade", "classAssignments.subject"
    })
    Optional<Teacher> findById(Long id);

    @EntityGraph(attributePaths = {"profile", "profile.account"})
    Optional<Teacher> findByProfileId(Long profileId);

    long countByProfileAccountId(Long accountId);

    @EntityGraph(attributePaths = {"profile", "profile.account"})
    Page<Teacher> findByProfileAccountId(Long accountId, Pageable pageable);
}
