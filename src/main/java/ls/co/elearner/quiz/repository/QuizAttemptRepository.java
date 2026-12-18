package ls.co.elearner.quiz.repository;

import ls.co.elearner.quiz.entity.QuizAttempt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface QuizAttemptRepository extends JpaRepository<QuizAttempt, Long> {

    List<QuizAttempt> findByQuizId(Long quizId);

    List<QuizAttempt> findByQuizIdAndLearnerIdOrderByStartedAtDesc(Long quizId, Long learnerId);

    Optional<QuizAttempt> findByIdAndLearnerId(Long id, Long learnerId);

    List<QuizAttempt> findByLearnerIdOrderByStartedAtDesc(Long learnerId);

    List<QuizAttempt> findByQuizIdIn(List<Long> quizIds);
}
