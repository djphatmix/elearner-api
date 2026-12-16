package ls.co.elearner.teacher.repository;

import ls.co.elearner.teacher.entity.TeacherClassAssignment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TeacherClassAssignmentRepository extends JpaRepository<TeacherClassAssignment, Long> {

    long countByGroupGradeAccountId(Long accountId);
}
