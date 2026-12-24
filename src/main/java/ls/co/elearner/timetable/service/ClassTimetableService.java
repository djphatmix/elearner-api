package ls.co.elearner.timetable.service;

import ls.co.elearner.timetable.dto.TimetableLessonRequest;
import ls.co.elearner.timetable.entity.TimetableEntry;

import java.util.List;

public interface ClassTimetableService {

    /** All lessons across every class in the account for the given year, ordered by period start time. */
    List<TimetableEntry> listForAccount(Long accountId, Integer year);

    /**
     * Replaces a class's whole timetable: afterwards the class has exactly these lessons. Lessons at a slot that
     * already has an entry keep their id; lessons at new slots are created; slots no longer present are removed.
     * All-or-nothing: nothing is saved if any lesson is invalid.
     */
    void replaceClassTimetable(Long classId, Long accountId, Integer year, List<TimetableLessonRequest> lessons);
}
