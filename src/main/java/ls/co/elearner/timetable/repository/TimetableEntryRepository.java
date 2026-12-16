package ls.co.elearner.timetable.repository;

import ls.co.elearner.timetable.entity.TimetableEntry;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TimetableEntryRepository extends JpaRepository<TimetableEntry, Long> {

    @EntityGraph(attributePaths = {"group", "group.grade", "subject", "period", "teacher"})
    List<TimetableEntry> findByGroupGradeAccountIdOrderByPeriodStartTimeAsc(Long accountId);

    @EntityGraph(attributePaths = {"group", "subject", "period", "teacher"})
    List<TimetableEntry> findByGroupIdOrderByPeriodStartTimeAsc(Long groupId);

    @EntityGraph(attributePaths = {"group", "group.grade", "subject", "period"})
    List<TimetableEntry> findByTeacherProfileIdOrderByPeriodStartTimeAsc(Long profileId);

    long countByGroupGradeAccountId(Long accountId);

    boolean existsByTeacherIdAndDayOfWeekAndPeriodIdAndGroupIdNot(Long teacherId, String dayOfWeek, Long periodId, Long groupId);
}
