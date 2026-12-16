package ls.co.elearner.grade.controller;

import jakarta.validation.Valid;
import ls.co.elearner.grade.dto.CreateGradeRequest;
import ls.co.elearner.grade.dto.CreateGradesBulkRequest;
import ls.co.elearner.grade.dto.CreateGradesBulkResponse;
import ls.co.elearner.grade.dto.CreateGroupRequest;
import ls.co.elearner.grade.dto.GradeListResponse;
import ls.co.elearner.grade.dto.GradeResponse;
import ls.co.elearner.grade.dto.GroupResponse;
import ls.co.elearner.grade.dto.UpdateGradeRequest;
import ls.co.elearner.grade.mapper.GradeMapper;
import ls.co.elearner.grade.entity.Group;
import ls.co.elearner.grade.service.GradeService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/grades")
public class GradeController {

    private final GradeService gradeService;

    public GradeController(GradeService gradeService) {
        this.gradeService = gradeService;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public GradeResponse createGrade(@Valid @RequestBody CreateGradeRequest request) {
        return gradeService.toResponse(gradeService.createGrade(request));
    }

    @PostMapping(value = "/bulk", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public CreateGradesBulkResponse createGrades(@Valid @RequestBody CreateGradesBulkRequest request) {
        List<String> skipped = new ArrayList<>();
        List<GradeResponse> created = gradeService.createGrades(request.accountId(), request.names(), request.multiGrouped(), skipped).stream()
                .map(gradeService::toResponse)
                .toList();
        return new CreateGradesBulkResponse(created, skipped);
    }

    @GetMapping
    public List<GradeListResponse> listGrades(@RequestParam Long accountId) {
        return gradeService.listGrades(accountId).stream()
                .map(gradeService::toListResponse)
                .toList();
    }

    @GetMapping("/groups")
    public List<GroupResponse> listSchoolGroups(@RequestParam Long accountId) {
        return toGroupResponses(gradeService.listGroupsForAccount(accountId));
    }

    @GetMapping("/{id}")
    public GradeResponse getGrade(@PathVariable Long id) {
        return gradeService.toResponse(gradeService.getGrade(id));
    }

    @PutMapping("/{id}")
    public GradeResponse updateGrade(@PathVariable Long id, @Valid @RequestBody UpdateGradeRequest request) {
        return gradeService.toResponse(gradeService.updateGrade(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteGrade(@PathVariable Long id) {
        gradeService.deleteGrade(id);
    }

    @PostMapping(value = "/{gradeId}/groups", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public GroupResponse addGroup(@PathVariable Long gradeId, @Valid @RequestBody CreateGroupRequest request) {
        return GradeMapper.toGroupResponse(gradeService.addGroup(gradeId, request));
    }

    @GetMapping("/{gradeId}/groups")
    public List<GroupResponse> listGroups(@PathVariable Long gradeId) {
        return toGroupResponses(gradeService.listGroups(gradeId));
    }

    @PutMapping("/{gradeId}/groups/{groupId}")
    public GroupResponse updateGroup(@PathVariable Long gradeId,
                                     @PathVariable Long groupId,
                                     @Valid @RequestBody CreateGroupRequest request) {
        return GradeMapper.toGroupResponse(gradeService.updateGroup(gradeId, groupId, request));
    }

    @DeleteMapping("/{gradeId}/groups/{groupId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteGroup(@PathVariable Long gradeId, @PathVariable Long groupId) {
        gradeService.deleteGroup(gradeId, groupId);
    }

    /**
     * Resolves learner counts for all groups in a single query instead of one request per group.
     */
    private List<GroupResponse> toGroupResponses(List<Group> groups) {
        Map<Long, Long> counts = gradeService.countLearnersByGroupIds(groups.stream().map(Group::getId).toList());
        return groups.stream()
                .map(group -> GradeMapper.toGroupResponse(group, counts.getOrDefault(group.getId(), 0L)))
                .toList();
    }
}
