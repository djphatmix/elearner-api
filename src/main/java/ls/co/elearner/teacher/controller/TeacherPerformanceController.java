package ls.co.elearner.teacher.controller;

import ls.co.elearner.auth.security.AuthContext;
import ls.co.elearner.teacher.dto.TeacherPerformanceResponse;
import ls.co.elearner.teacher.service.TeacherPerformanceService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/teachers")
public class TeacherPerformanceController {

    private final TeacherPerformanceService teacherPerformanceService;

    public TeacherPerformanceController(TeacherPerformanceService teacherPerformanceService) {
        this.teacherPerformanceService = teacherPerformanceService;
    }

    @GetMapping("/{id}/performance")
    public TeacherPerformanceResponse getPerformance(@PathVariable Long id) {
        return teacherPerformanceService.getPerformance(id, AuthContext.get());
    }
}
