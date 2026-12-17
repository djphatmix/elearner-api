package ls.co.elearner.teacher.dto;

import java.time.Instant;
import java.util.List;

public record AttendanceRegisterResponse(List<RegisterLearnerDto> learners, Instant recordedAt) {

    public record RegisterLearnerDto(Long learnerId, String firstName, String lastName, String status) {
    }
}
