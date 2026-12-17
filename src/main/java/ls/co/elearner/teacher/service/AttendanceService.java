package ls.co.elearner.teacher.service;

import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.teacher.dto.AttendanceClassLessonsResponse;
import ls.co.elearner.teacher.dto.AttendanceRegisterResponse;
import ls.co.elearner.teacher.dto.RecordedAttendanceLessonDto;
import ls.co.elearner.teacher.dto.SaveAttendanceRequest;

import java.time.LocalDate;
import java.util.List;

public interface AttendanceService {

    List<RecordedAttendanceLessonDto> listRecordedLessons(Long profileId, LocalDate date, AuthenticatedUser caller);

    AttendanceClassLessonsResponse listClassLessons(Long profileId, Long groupId, LocalDate date, AuthenticatedUser caller);

    AttendanceRegisterResponse getRegister(Long profileId, Long groupId, Long periodId, LocalDate date, AuthenticatedUser caller);

    AttendanceRegisterResponse saveRegister(Long profileId, SaveAttendanceRequest request, AuthenticatedUser caller);
}
