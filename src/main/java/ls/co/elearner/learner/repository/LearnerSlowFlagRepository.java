package ls.co.elearner.learner.repository;

import ls.co.elearner.learner.entity.LearnerSlowFlag;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface LearnerSlowFlagRepository extends JpaRepository<LearnerSlowFlag, Long> {

    Optional<LearnerSlowFlag> findByLearnerIdAndTeacherIdAndSubjectId(Long learnerId, Long teacherId, Long subjectId);

    List<LearnerSlowFlag> findByTeacherIdAndLearnerIdIn(Long teacherId, Collection<Long> learnerIds);

    long countByTeacherIdAndLearnerGroupIdIn(Long teacherId, Collection<Long> groupIds);

    List<LearnerSlowFlag> findByTeacherIdAndLearnerGroupIdIn(Long teacherId, Collection<Long> groupIds);
}
