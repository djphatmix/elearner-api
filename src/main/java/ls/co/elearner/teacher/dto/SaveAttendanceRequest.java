package ls.co.elearner.teacher.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.List;

public record SaveAttendanceRequest(
        @NotNull Long groupId,
        @NotNull LocalDate lessonDate,
        @NotNull Long periodId,
        @Valid @NotNull List<AttendanceEntryDto> entries
) {

    public record AttendanceEntryDto(@NotNull Long learnerId, @NotNull String status) {
    }
}
