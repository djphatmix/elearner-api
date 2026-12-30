package ls.co.elearner.learner.controller;

import jakarta.validation.Valid;
import ls.co.elearner.auth.security.AuthContext;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.profile.dto.CreatedProfileResponse;
import ls.co.elearner.learner.dto.AllocateLearnersRequest;
import ls.co.elearner.learner.dto.AllocationHistoryResponse;
import ls.co.elearner.learner.dto.CreateLearnerRequest;
import ls.co.elearner.learner.dto.LearnerAllocationResponse;
import ls.co.elearner.learner.dto.LearnerListItemResponse;
import ls.co.elearner.learner.dto.LearnerResponse;
import ls.co.elearner.learner.dto.UpdateLearnerRequest;
import ls.co.elearner.learner.mapper.LearnerGroupAllocationMapper;
import ls.co.elearner.learner.mapper.LearnerMapper;
import ls.co.elearner.learner.service.LearnerService;
import ls.co.elearner.profile.enums.Role;
import ls.co.elearner.timetable.dto.MyTimetableEntryResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/learners")
public class LearnerController {

    private final LearnerService learnerService;

    public LearnerController(LearnerService learnerService) {
        this.learnerService = learnerService;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public CreatedProfileResponse addLearner(@Valid @RequestBody CreateLearnerRequest createLearnerRequest) {
        return new CreatedProfileResponse(learnerService.addLearner(createLearnerRequest));
    }

    @GetMapping
    public LearnerResponse listLearners(
            @RequestParam Long accountId,
            @RequestParam(required = false) Long gradeId,
            @RequestParam(required = false) Long groupId,
            @RequestParam(required = false) Boolean unassignedOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return LearnerMapper.toResponse(learnerService.listLearners(accountId, gradeId, groupId, unassignedOnly, pageable));
    }

    @GetMapping("/{id}")
    public LearnerListItemResponse getLearner(@PathVariable Long id) {
        return LearnerMapper.toListItemResponse(learnerService.getLearner(id));
    }

    @GetMapping("/profile/{profileId}")
    public LearnerListItemResponse getLearnerByProfile(@PathVariable Long profileId) {
        var caller = AuthContext.get();
        if (caller == null) {
            throw new ApiException("Sign in to continue", HttpStatus.UNAUTHORIZED);
        }
        boolean staff = caller.role() == Role.SUPER_ADMIN || caller.role() == Role.ADMIN || caller.role() == Role.TEACHER;
        if (!staff && !(caller.role() == Role.LEARNER && caller.profileId().equals(profileId))) {
            throw new ApiException("You can only view your own learner record", HttpStatus.FORBIDDEN);
        }
        return LearnerMapper.toListItemResponse(learnerService.getLearnerByProfile(profileId));
    }

    @GetMapping("/{learnerId}/timetable")
    public List<MyTimetableEntryResponse> getLearnerTimetable(@PathVariable Long learnerId) {
        var caller = AuthContext.get();
        if (caller == null) {
            throw new ApiException("Sign in to continue", HttpStatus.UNAUTHORIZED);
        }
        boolean staff = caller.role() == Role.SUPER_ADMIN || caller.role() == Role.ADMIN || caller.role() == Role.TEACHER;
        return learnerService.getLearnerTimetable(learnerId, caller.profileId(), staff);
    }

    @GetMapping("/{id}/allocation-history")
    public List<AllocationHistoryResponse> getAllocationHistory(@PathVariable Long id) {
        return learnerService.listAllocationHistory(id).stream()
                .map(LearnerGroupAllocationMapper::toResponse)
                .toList();
    }

    @PutMapping("/{id}")
    public void updateLearner(@PathVariable Long id,
                              @Valid @RequestBody UpdateLearnerRequest updateLearnerRequest) {
        learnerService.updateLearner(id, updateLearnerRequest);
    }

    @GetMapping("/allocation")
    public List<LearnerAllocationResponse> listAllocations(@RequestParam Long accountId) {
        return learnerService.listAllocations(accountId).stream()
                .map(learner -> new LearnerAllocationResponse(
                        learner.getId(),
                        learner.getGroup() == null ? null : learner.getGroup().getId(),
                        learner.getGroup() == null ? null : learner.getGroup().getGrade().getId()))
                .toList();
    }

    @PutMapping("/allocation")
    public void allocateLearners(@Valid @RequestBody AllocateLearnersRequest allocateLearnersRequest) {
        learnerService.allocateLearners(allocateLearnersRequest);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteLearner(@PathVariable Long id) {
        learnerService.deleteLearner(id);
    }
}
