package ls.co.elearner.teacher.controller;

import jakarta.validation.Valid;
import ls.co.elearner.teacher.dto.CreateTeacherRequest;
import ls.co.elearner.teacher.dto.TeacherResponse;
import ls.co.elearner.teacher.dto.UpdateTeacherRequest;
import ls.co.elearner.teacher.mapper.TeacherMapper;
import ls.co.elearner.teacher.service.TeacherService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/teachers")
public class TeacherController {

    private final TeacherService teacherService;

    public TeacherController(TeacherService teacherService) {
        this.teacherService = teacherService;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public void addTeacher(@Valid @RequestBody CreateTeacherRequest createTeacherRequest) {
        teacherService.addTeacher(createTeacherRequest);
    }

    @GetMapping
    public TeacherResponse listTeachers(
            @RequestParam Long accountId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "profile.createdAt"));
        return TeacherMapper.toResponse(teacherService.listTeachers(accountId, pageable));
    }

    @PutMapping("/{id}")
    public void updateTeacher(@PathVariable Long id,
                              @Valid @RequestBody UpdateTeacherRequest updateTeacherRequest) {
        teacherService.updateTeacher(id, updateTeacherRequest);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTeacher(@PathVariable Long id) {
        teacherService.deleteTeacher(id);
    }
}
