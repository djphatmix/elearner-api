package ls.co.elearner.timetable.repository;

import ls.co.elearner.timetable.entity.TimetableEntry;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TimetableEntryRepository extends JpaRepository<TimetableEntry, Long> {

    @EntityGraph(attributePaths = {"group", "group.grade", "subject", "period", "teacher"})
    List<TimetableEntry> findByGroupGradeAccountIdAndYearOrderByPeriodStartTimeAsc(Long accountId, Integer year);

    @EntityGraph(attributePaths = {"group", "group.grade", "subject", "period", "teacher"})
    List<TimetableEntry> findByGroupGradeAccountIdOrderByPeriodStartTimeAsc(Long accountId);

    @EntityGraph(attributePaths = {"group", "subject", "period", "teacher", "teacher.profile"})
    List<TimetableEntry> findByGroupIdAndYearOrderByPeriodStartTimeAsc(Long groupId, Integer year);

    @EntityGraph(attributePaths = {"group", "subject", "period", "teacher", "teacher.profile"})
    List<TimetableEntry> findByGroupIdOrderByPeriodStartTimeAsc(Long groupId);

    @EntityGraph(attributePaths = {"group", "group.grade", "subject", "period"})
    List<TimetableEntry> findByTeacherProfileIdOrderByPeriodStartTimeAsc(Long profileId);

    @EntityGraph(attributePaths = {"group", "group.grade", "subject", "period"})
    Optional<TimetableEntry> findFirstByTeacherProfileIdAndGroupIdAndPeriodIdAndDayOfWeek(Long profileId, Long groupId, Long periodId, String dayOfWeek);

    @EntityGraph(attributePaths = {"group", "group.grade", "subject", "period"})
    List<TimetableEntry> findByTeacherProfileIdAndDayOfWeekOrderByPeriodStartTimeAsc(Long profileId, String dayOfWeek);

    @EntityGraph(attributePaths = {"group", "group.grade", "subject", "period"})
    List<TimetableEntry> findByGroupIdAndDayOfWeekOrderByPeriodStartTimeAsc(Long groupId, String dayOfWeek);

    boolean existsByTeacherProfileIdAndGroupIdAndSubjectId(Long profileId, Long groupId, Long subjectId);

    boolean existsByTeacherProfileIdAndGroupId(Long profileId, Long groupId);

    long countByGroupGradeAccountId(Long accountId);

    boolean existsByTeacherIdAndYearAndDayOfWeekAndPeriodIdAndGroupIdNot(Long teacherId, Integer year, String dayOfWeek, Long periodId, Long groupId);
}
