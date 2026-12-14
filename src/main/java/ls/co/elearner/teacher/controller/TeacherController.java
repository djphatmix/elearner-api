package ls.co.elearner.teacher.controller;

import jakarta.validation.Valid;
import ls.co.elearner.teacher.dto.CreateTeacherRequest;
import ls.co.elearner.teacher.dto.TeacherClassAssignmentRequest;
import ls.co.elearner.teacher.dto.TeacherClassAssignmentResponse;
import ls.co.elearner.teacher.dto.TeacherDetailResponse;
import ls.co.elearner.teacher.dto.TeacherListItemResponse;
import ls.co.elearner.teacher.dto.TeacherResponse;
import ls.co.elearner.teacher.dto.UpdatePersonalDetailsRequest;
import ls.co.elearner.teacher.dto.UpdateTeacherRequest;
import ls.co.elearner.teacher.mapper.TeacherMapper;
import ls.co.elearner.teacher.service.TeacherService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/teachers")
public class TeacherController {

    private final TeacherService teacherService;

    public TeacherController(TeacherService teacherService) {
        this.teacherService = teacherService;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public TeacherListItemResponse addTeacher(@Valid @RequestBody CreateTeacherRequest createTeacherRequest) {
        return TeacherMapper.toListItemResponse(teacherService.addTeacher(createTeacherRequest));
    }

    @GetMapping
    public TeacherResponse listTeachers(
            @RequestParam Long accountId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "profile.createdAt"));
        return TeacherMapper.toResponse(teacherService.listTeachers(accountId, pageable));
    }

    @GetMapping("/{id}")
    public TeacherDetailResponse getTeacher(@PathVariable Long id) {
        return teacherService.getTeacherDetails(id);
    }

    @PutMapping("/{id}")
    public TeacherDetailResponse updateTeacher(@PathVariable Long id,
                              @Valid @RequestBody UpdateTeacherRequest updateTeacherRequest) {
        return teacherService.updateTeacher(id, updateTeacherRequest);
    }

    @PutMapping("/{id}/personal")
    public TeacherDetailResponse updatePersonalDetails(@PathVariable Long id,
                                                       @Valid @RequestBody UpdatePersonalDetailsRequest request) {
        return teacherService.updatePersonalDetails(id, request);
    }

    @GetMapping("/{id}/class-assignments")
    public List<TeacherClassAssignmentResponse> getClassAssignments(@PathVariable Long id) {
        return teacherService.getClassAssignments(id);
    }

    @PutMapping("/{id}/class-assignments")
    public List<TeacherClassAssignmentResponse> replaceClassAssignments(
            @PathVariable Long id,
            @Valid @RequestBody List<@Valid TeacherClassAssignmentRequest> requests) {
        return teacherService.replaceClassAssignments(id, requests);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTeacher(@PathVariable Long id) {
        teacherService.deleteTeacher(id);
    }
}
