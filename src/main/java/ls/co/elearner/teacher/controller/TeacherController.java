package ls.co.elearner.teacher.controller;

import jakarta.validation.Valid;
import ls.co.elearner.auth.security.AuthContext;
import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.grade.service.GradeService;
import ls.co.elearner.subject.dto.SubjectTopicUsage;
import ls.co.elearner.subject.dto.SubjectTopicsResponse;
import ls.co.elearner.teacher.dto.AddClassSubjectTopicRequest;
import ls.co.elearner.teacher.dto.CreateTeacherRequest;
import ls.co.elearner.teacher.dto.TeacherClassAssignmentRequest;
import ls.co.elearner.teacher.dto.TeacherClassAssignmentResponse;
import ls.co.elearner.teacher.dto.TeacherDetailResponse;
import ls.co.elearner.teacher.dto.TeacherListItemResponse;
import ls.co.elearner.teacher.dto.TeacherQualificationDto;
import ls.co.elearner.teacher.dto.TeacherResponse;
import ls.co.elearner.teacher.dto.TeacherSpecialityDto;
import ls.co.elearner.teacher.dto.SlowLearnerFlagResponse;
import ls.co.elearner.teacher.dto.TeacherSpecialitiesResponse;
import ls.co.elearner.teacher.dto.TimetableEntryResponse;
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
import java.util.Map;
import ls.co.elearner.teacher.entity.TeacherClassAssignment;

@RestController
@RequestMapping("/api/teachers")
public class TeacherController {

    private final TeacherService teacherService;
    private final GradeService gradeService;

    public TeacherController(TeacherService teacherService, GradeService gradeService) {
        this.teacherService = teacherService;
        this.gradeService = gradeService;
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
        return TeacherMapper.toDetailResponse(teacherService.getTeacherDetails(id));
    }

    @PutMapping("/{id}")
    public TeacherDetailResponse updateTeacher(@PathVariable Long id,
                              @Valid @RequestBody UpdateTeacherRequest updateTeacherRequest) {
        return TeacherMapper.toDetailResponse(teacherService.updateTeacher(id, updateTeacherRequest));
    }

    @PutMapping("/{id}/personal")
    public TeacherDetailResponse updatePersonalDetails(@PathVariable Long id,
                                                       @Valid @RequestBody UpdatePersonalDetailsRequest request) {
        return TeacherMapper.toDetailResponse(teacherService.updatePersonalDetails(id, request));
    }

    @GetMapping("/profile/{profileId}")
    public TeacherDetailResponse getTeacherByProfile(@PathVariable Long profileId) {
        return TeacherMapper.toDetailResponse(teacherService.getTeacherByProfile(profileId, AuthContext.get()));
    }

    @GetMapping("/{profileId}/classes")
    public List<TeacherClassAssignmentResponse> getOwnClassAssignments(@PathVariable Long profileId) {
        AuthenticatedUser caller = AuthContext.get();
        return toResponsesWithLearnerCounts(teacherService.getOwnClassAssignments(profileId, caller));
    }

    @GetMapping("/{profileId}/assessments/subjects/{subjectId}/topics")
    public SubjectTopicsResponse getClassSubjectTopics(@PathVariable Long profileId,
                                                       @PathVariable Long subjectId,
                                                       @RequestParam Long groupId) {
        return teacherService.getClassSubjectTopics(profileId, AuthContext.get(), groupId, subjectId);
    }

    @PostMapping(value = "/{profileId}/assessments/subjects/{subjectId}/topics",
            consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public SubjectTopicUsage addClassSubjectTopic(@PathVariable Long profileId,
                                                  @PathVariable Long subjectId,
                                                  @Valid @RequestBody AddClassSubjectTopicRequest request) {
        return teacherService.addClassSubjectTopic(profileId, AuthContext.get(), request.groupId(), subjectId,
                request.name());
    }

    @GetMapping("/{profileId}/timetable")
    public List<TimetableEntryResponse> getOwnTimetable(@PathVariable Long profileId) {
        AuthenticatedUser caller = AuthContext.get();
        return teacherService.getOwnTimetable(profileId, caller).stream()
                .map(TeacherMapper::toTimetableEntryResponse)
                .toList();
    }

    @GetMapping("/{profileId}/slow-learner-flags")
    public List<SlowLearnerFlagResponse> getOwnSlowLearnerFlags(@PathVariable Long profileId) {
        return teacherService.getOwnSlowLearnerFlags(profileId, AuthContext.get());
    }

    @GetMapping("/{id}/class-assignments")
    public List<TeacherClassAssignmentResponse> getClassAssignments(@PathVariable Long id) {
        return toResponsesWithLearnerCounts(teacherService.getClassAssignments(id));
    }

    @GetMapping("/{id}/qualifications")
    public List<TeacherQualificationDto> getQualifications(@PathVariable Long id) {
        return teacherService.getQualifications(id).stream()
                .map(TeacherMapper::toQualificationDto)
                .toList();
    }

    @PostMapping("/{id}/qualifications")
    @ResponseStatus(HttpStatus.CREATED)
    public TeacherQualificationDto addQualification(@PathVariable Long id,
                                                    @Valid @RequestBody TeacherQualificationDto request) {
        return TeacherMapper.toQualificationDto(teacherService.addQualification(id, request));
    }

    @PutMapping("/{id}/qualifications")
    public List<TeacherQualificationDto> replaceQualifications(
            @PathVariable Long id,
            @Valid @RequestBody List<@Valid TeacherQualificationDto> requests) {
        return teacherService.replaceQualifications(id, requests).stream()
                .map(TeacherMapper::toQualificationDto)
                .toList();
    }

    @GetMapping("/specialities")
    public List<TeacherSpecialitiesResponse> getSpecialitiesForAccount(@RequestParam Long accountId) {
        return teacherService.getSpecialitiesForAccount(accountId).stream()
                .map(TeacherMapper::toSpecialitiesResponse)
                .toList();
    }

    @GetMapping("/{id}/specialities")
    public List<TeacherSpecialityDto> getSpecialities(@PathVariable Long id) {
        return teacherService.getSpecialities(id).stream()
                .map(TeacherMapper::toSpecialityDto)
                .toList();
    }

    @PutMapping("/{id}/specialities")
    public List<TeacherSpecialityDto> replaceSpecialities(
            @PathVariable Long id,
            @Valid @RequestBody List<@Valid TeacherSpecialityDto> requests) {
        return teacherService.replaceSpecialities(id, requests).stream()
                .map(TeacherMapper::toSpecialityDto)
                .toList();
    }

    @PutMapping("/{id}/class-assignments")
    public List<TeacherClassAssignmentResponse> replaceClassAssignments(
            @PathVariable Long id,
            @Valid @RequestBody List<@Valid TeacherClassAssignmentRequest> requests) {
        return toResponsesWithLearnerCounts(teacherService.replaceClassAssignments(id, requests));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTeacher(@PathVariable Long id) {
        teacherService.deleteTeacher(id);
    }

    /** Attaches each assignment's current learner count and class-teacher flag, batched per distinct class. */
    private List<TeacherClassAssignmentResponse> toResponsesWithLearnerCounts(List<TeacherClassAssignment> assignments) {
        List<Long> groupIds = assignments.stream().map(a -> a.getGroup().getId()).distinct().toList();
        Map<Long, Long> learnerCounts = gradeService.countLearnersByGroupIds(groupIds);
        return assignments.stream()
                .map(a -> {
                    long learnerCount = learnerCounts.getOrDefault(a.getGroup().getId(), 0L);
                    boolean classTeacher = a.getGroup().getClassTeacher() != null
                            && a.getGroup().getClassTeacher().getId().equals(a.getTeacher().getId());
                    return TeacherMapper.toClassAssignmentResponse(a, learnerCount, classTeacher);
                })
                .toList();
    }
}
