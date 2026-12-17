package ls.co.elearner.teacher.controller;

import jakarta.validation.Valid;
import ls.co.elearner.auth.security.AuthContext;
import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.teacher.dto.AttendanceClassLessonsResponse;
import ls.co.elearner.teacher.dto.AttendanceRegisterResponse;
import ls.co.elearner.teacher.dto.RecordedAttendanceLessonDto;
import ls.co.elearner.teacher.dto.SaveAttendanceRequest;
import ls.co.elearner.teacher.service.AttendanceService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/teachers/{profileId}/attendance")
public class AttendanceController {

    private final AttendanceService attendanceService;

    public AttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @GetMapping("/recorded")
    public List<RecordedAttendanceLessonDto> listRecordedLessons(
            @PathVariable Long profileId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        AuthenticatedUser caller = AuthContext.get();
        return attendanceService.listRecordedLessons(profileId, date, caller);
    }

    @GetMapping("/groups/{groupId}/lessons")
    public AttendanceClassLessonsResponse listClassLessons(
            @PathVariable Long profileId,
            @PathVariable Long groupId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        AuthenticatedUser caller = AuthContext.get();
        return attendanceService.listClassLessons(profileId, groupId, date, caller);
    }

    @GetMapping("/groups/{groupId}/periods/{periodId}/register")
    public AttendanceRegisterResponse getRegister(
            @PathVariable Long profileId,
            @PathVariable Long groupId,
            @PathVariable Long periodId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        AuthenticatedUser caller = AuthContext.get();
        return attendanceService.getRegister(profileId, groupId, periodId, date, caller);
    }

    @PutMapping("/register")
    public AttendanceRegisterResponse saveRegister(
            @PathVariable Long profileId,
            @Valid @RequestBody SaveAttendanceRequest request) {
        AuthenticatedUser caller = AuthContext.get();
        return attendanceService.saveRegister(profileId, request, caller);
    }
}
