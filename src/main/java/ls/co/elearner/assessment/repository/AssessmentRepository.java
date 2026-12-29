package ls.co.elearner.assessment.repository;

import ls.co.elearner.assessment.entity.Assessment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AssessmentRepository extends JpaRepository<Assessment, Long> {

    List<Assessment> findByAccountIdAndGroupIdAndDueDateBetween(Long accountId, Long groupId,
                                                                LocalDate from, LocalDate to);

    List<Assessment> findByAccountIdAndGroupIdAndAssignedDateBetween(Long accountId, Long groupId,
                                                                     LocalDate from, LocalDate to);

    List<Assessment> findByAccountIdAndGroupId(Long accountId, Long groupId);

    List<Assessment> findByAccountIdAndGroupIdAndSubjectId(Long accountId, Long groupId, Long subjectId);

    Optional<Assessment> findByIdAndAccountId(Long id, Long accountId);

    List<Assessment> findByGroupIdOrderByDueDateAscIdAsc(Long groupId);

    List<Assessment> findByQuizId(Long quizId);

    Optional<Assessment> findByQuizIdAndGroupId(Long quizId, Long groupId);

}
