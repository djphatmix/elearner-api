package ls.co.elearner.assessment.repository;

import ls.co.elearner.assessment.entity.AssessmentMark;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AssessmentMarkRepository extends JpaRepository<AssessmentMark, Long> {

    List<AssessmentMark> findByAssessmentIdIn(List<Long> assessmentIds);

    List<AssessmentMark> findByAssessmentIdInAndLearnerId(List<Long> assessmentIds, Long learnerId);

    List<AssessmentMark> findByAssessmentId(Long assessmentId);

    void deleteByAssessmentId(Long assessmentId);
}
