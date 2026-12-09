package ls.co.elearner.academichistory.repository;

import ls.co.elearner.academichistory.entity.AcademicHistory;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AcademicHistoryRepository extends JpaRepository<AcademicHistory, Long> {

    @EntityGraph(attributePaths = "learner")
    Optional<AcademicHistory> findByLearnerId(Long learnerId);
}
