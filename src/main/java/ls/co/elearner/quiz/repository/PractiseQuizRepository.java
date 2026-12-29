package ls.co.elearner.quiz.repository;

import ls.co.elearner.quiz.entity.PractiseQuiz;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PractiseQuizRepository extends JpaRepository<PractiseQuiz, Long> {

    Optional<PractiseQuiz> findByIdAndLearnerId(Long id, Long learnerId);

    List<PractiseQuiz> findByLearnerIdOrderByStartedAtDesc(Long learnerId);

    boolean existsByLearnerIdAndCompletedAtIsNull(Long learnerId);
}
