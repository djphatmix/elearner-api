package ls.co.elearner.assessment.dto;

import java.time.LocalDate;
import java.util.List;

public record RecentAttendanceResponse(LocalDate from, LocalDate to, String termName, List<LearnerAttendanceResponse.Day> days) {
}
