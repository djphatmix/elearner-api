package ls.co.elearner.teacher.repository;

import ls.co.elearner.teacher.entity.AttendanceRecord;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface AttendanceRecordRepository extends JpaRepository<AttendanceRecord, Long> {

    @EntityGraph(attributePaths = {"learner", "learner.profile", "timetableEntry"})
    List<AttendanceRecord> findByTimetableEntryIdAndLessonDate(Long timetableEntryId, LocalDate lessonDate);

    List<AttendanceRecord> findByTimetableEntryIdInAndLessonDate(List<Long> timetableEntryIds, LocalDate lessonDate);

    List<AttendanceRecord> findByTimetableEntryIdAndLearnerIdAndLessonDate(Long timetableEntryId, Long learnerId, LocalDate lessonDate);

    @EntityGraph(attributePaths = {"timetableEntry", "timetableEntry.group", "timetableEntry.period"})
    List<AttendanceRecord> findByTimetableEntryTeacherProfileIdAndLessonDate(Long profileId, LocalDate lessonDate);

    @EntityGraph(attributePaths = {"learner"})
    List<AttendanceRecord> findByTimetableEntryIdAndLessonDateAndLearnerIdIn(Long timetableEntryId, LocalDate lessonDate, List<Long> learnerIds);

    @EntityGraph(attributePaths = {"timetableEntry", "timetableEntry.subject"})
    List<AttendanceRecord> findByLearnerIdAndLessonDateBetween(Long learnerId, LocalDate from, LocalDate to);
}
