package ls.co.elearner.assessment.controller;

import ls.co.elearner.assessment.dto.LearnerAttendanceResponse;
import ls.co.elearner.assessment.dto.RecentAttendanceResponse;
import ls.co.elearner.assessment.service.LearnerAttendanceService;
import ls.co.elearner.auth.security.AuthContext;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/learners/{learnerId}/attendance")
public class LearnerAttendanceController {

    private final LearnerAttendanceService learnerAttendanceService;

    public LearnerAttendanceController(LearnerAttendanceService learnerAttendanceService) {
        this.learnerAttendanceService = learnerAttendanceService;
    }

    @GetMapping
    public LearnerAttendanceResponse getAttendance(@PathVariable Long learnerId,
                                                   @RequestParam Long accountId,
                                                   @RequestParam(required = false) Long subjectId,
                                                   @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                                   @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return learnerAttendanceService.getAttendance(AuthContext.get(), accountId, learnerId, subjectId, from, to);
    }

    @GetMapping("/recent")
    public RecentAttendanceResponse getRecentAttendance(@PathVariable Long learnerId,
                                                        @RequestParam Long accountId,
                                                        @RequestParam(required = false) Long subjectId,
                                                        @RequestParam(defaultValue = "10") int days) {
        return learnerAttendanceService.getRecentAttendance(AuthContext.get(), accountId, learnerId, subjectId, days);
    }
}
