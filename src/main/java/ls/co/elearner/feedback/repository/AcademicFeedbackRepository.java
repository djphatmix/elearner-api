package ls.co.elearner.feedback.repository;

import ls.co.elearner.feedback.entity.AcademicFeedback;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AcademicFeedbackRepository extends JpaRepository<AcademicFeedback, Long> {

    @EntityGraph(attributePaths = {"authorProfile"})
    Page<AcademicFeedback> findByLearnerIdOrderByCreatedAtDesc(Long learnerId, Pageable pageable);

    long countByLearnerId(Long learnerId);

    @Override
    @EntityGraph(attributePaths = {"authorProfile", "learner"})
    Optional<AcademicFeedback> findById(Long id);
}
