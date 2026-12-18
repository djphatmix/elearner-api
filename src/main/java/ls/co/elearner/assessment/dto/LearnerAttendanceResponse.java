package ls.co.elearner.assessment.dto;

import java.time.LocalDate;
import java.util.List;

public record LearnerAttendanceResponse(LocalDate from, LocalDate to, List<Day> days) {

    public record Day(LocalDate date, String status) {
    }
}
