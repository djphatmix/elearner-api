package ls.co.elearner.quiz.repository;

import ls.co.elearner.quiz.entity.Quiz;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface QuizRepository extends JpaRepository<Quiz, Long> {

    List<Quiz> findByGradeIdAndSubjectIdOrderByTopicAsc(Long gradeId, Long subjectId);

    Optional<Quiz> findByIdAndGradeId(Long id, Long gradeId);
}
