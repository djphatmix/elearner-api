package ls.co.elearner.timetable.mapper;

import ls.co.elearner.timetable.dto.ClassTimetableEntryResponse;
import ls.co.elearner.timetable.entity.TimetableEntry;

public final class TimetableMapper {

    private TimetableMapper() {
    }

    public static ClassTimetableEntryResponse toResponse(TimetableEntry entry) {
        return new ClassTimetableEntryResponse(
                entry.getId(),
                entry.getGroup().getId(),
                entry.getYear(),
                entry.getPeriod().getId(),
                entry.getDayOfWeek(),
                entry.getSubject().getId(),
                entry.getTeacher() != null ? entry.getTeacher().getId() : null,
                entry.getRoom()
        );
    }
}
