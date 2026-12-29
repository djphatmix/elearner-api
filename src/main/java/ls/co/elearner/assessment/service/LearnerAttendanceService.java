package ls.co.elearner.assessment.service;

import ls.co.elearner.assessment.dto.LearnerAttendanceResponse;
import ls.co.elearner.assessment.dto.RecentAttendanceResponse;
import ls.co.elearner.auth.security.AuthenticatedUser;

import java.time.LocalDate;

public interface LearnerAttendanceService {

    LearnerAttendanceResponse getAttendance(AuthenticatedUser caller, Long accountId, Long learnerId, Long subjectId, LocalDate from, LocalDate to);

    RecentAttendanceResponse getRecentAttendance(AuthenticatedUser caller, Long accountId, Long learnerId, Long subjectId, int schoolDays);
}
