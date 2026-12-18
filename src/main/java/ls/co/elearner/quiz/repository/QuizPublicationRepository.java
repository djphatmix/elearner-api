package ls.co.elearner.quiz.repository;

import ls.co.elearner.quiz.entity.QuizPublication;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface QuizPublicationRepository extends JpaRepository<QuizPublication, Long> {

    Optional<QuizPublication> findByQuizId(Long quizId);

    List<QuizPublication> findByQuizIdIn(List<Long> quizIds);

    void deleteByQuizId(Long quizId);

    @Query("select qp from QuizPublication qp join qp.groupIds gid where gid = :groupId")
    List<QuizPublication> findByGroupId(@Param("groupId") Long groupId);
}
