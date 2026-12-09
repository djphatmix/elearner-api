package ls.co.elearner.grade.controller;

import jakarta.validation.Valid;
import ls.co.elearner.grade.dto.CreateGradeRequest;
import ls.co.elearner.grade.dto.CreateGroupRequest;
import ls.co.elearner.grade.dto.GradeResponse;
import ls.co.elearner.grade.dto.GroupResponse;
import ls.co.elearner.grade.dto.UpdateGradeRequest;
import ls.co.elearner.grade.mapper.GradeMapper;
import ls.co.elearner.grade.service.GradeService;
import ls.co.elearner.learner.dto.BulkAllocateLearnersRequest;
import ls.co.elearner.learner.dto.BulkAllocateLearnersResponse;
import ls.co.elearner.learner.service.LearnerService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/grades")
public class GradeController {

    private final GradeService gradeService;
    private final LearnerService learnerService;

    public GradeController(GradeService gradeService, LearnerService learnerService) {
        this.gradeService = gradeService;
        this.learnerService = learnerService;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public GradeResponse createGrade(@Valid @RequestBody CreateGradeRequest request) {
        return GradeMapper.toGradeResponse(gradeService.createGrade(request));
    }

    @GetMapping
    public List<GradeResponse> listGrades(@RequestParam Long accountId) {
        return gradeService.listGrades(accountId).stream()
                .map(GradeMapper::toGradeResponse)
                .toList();
    }

    @GetMapping("/{id}")
    public GradeResponse getGrade(@PathVariable Long id) {
        return GradeMapper.toGradeResponse(gradeService.getGrade(id));
    }

    @PutMapping("/{id}")
    public GradeResponse updateGrade(@PathVariable Long id,
                                     @Valid @RequestBody UpdateGradeRequest request) {
        return GradeMapper.toGradeResponse(gradeService.updateGrade(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteGrade(@PathVariable Long id) {
        gradeService.deleteGrade(id);
    }

    @PostMapping(value = "/{gradeId}/groups", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public GroupResponse addGroup(@PathVariable Long gradeId,
                                  @Valid @RequestBody CreateGroupRequest request) {
        return GradeMapper.toGroupResponse(gradeService.addGroup(gradeId, request));
    }

    @GetMapping("/{gradeId}/groups")
    public List<GroupResponse> listGroups(@PathVariable Long gradeId) {
        return gradeService.listGroups(gradeId).stream()
                .map(GradeMapper::toGroupResponse)
                .toList();
    }

    @PutMapping("/{gradeId}/groups/{groupId}")
    public GroupResponse renameGroup(@PathVariable Long gradeId,
                                     @PathVariable Long groupId,
                                     @Valid @RequestBody CreateGroupRequest request) {
        return GradeMapper.toGroupResponse(gradeService.renameGroup(gradeId, groupId, request));
    }

    @DeleteMapping("/{gradeId}/groups/{groupId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteGroup(@PathVariable Long gradeId, @PathVariable Long groupId) {
        gradeService.deleteGroup(gradeId, groupId);
    }

    @PostMapping(value = "/{gradeId}/groups/{groupId}/learners/allocate", consumes = MediaType.APPLICATION_JSON_VALUE)
    public BulkAllocateLearnersResponse allocateLearners(@PathVariable Long gradeId,
                                                         @PathVariable Long groupId,
                                                         @Valid @RequestBody BulkAllocateLearnersRequest request) {
        return learnerService.bulkAllocate(gradeId, groupId, request);
    }
}
