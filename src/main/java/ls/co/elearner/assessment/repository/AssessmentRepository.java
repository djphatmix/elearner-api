package ls.co.elearner.assessment.repository;

import ls.co.elearner.assessment.entity.Assessment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface AssessmentRepository extends JpaRepository<Assessment, Long> {

    List<Assessment> findByAccountIdAndGroupIdAndDueDateBetween(Long accountId, Long groupId,
                                                                LocalDate from, LocalDate to);

    List<Assessment> findByAccountIdAndGroupId(Long accountId, Long groupId);
}
