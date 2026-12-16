package ls.co.elearner.teacher.repository;

import ls.co.elearner.teacher.entity.TimetableEntry;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TimetableEntryRepository extends JpaRepository<TimetableEntry, Long> {

    @EntityGraph(attributePaths = {
            "classAssignment", "classAssignment.group", "classAssignment.subject",
            "period"
    })
    List<TimetableEntry> findByClassAssignmentTeacherProfileIdOrderByPeriodStartTimeAsc(Long profileId);
}
