package ls.co.elearner.subject.controller;

import jakarta.validation.Valid;
import ls.co.elearner.auth.security.AuthContext;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.profile.enums.Role;
import ls.co.elearner.subject.dto.CreateSubjectRequest;
import ls.co.elearner.subject.dto.SubjectResponse;
import ls.co.elearner.subject.dto.SubjectTopicsResponse;
import ls.co.elearner.subject.dto.SubjectWeightingRequest;
import ls.co.elearner.subject.dto.UpdateSubjectRequest;
import ls.co.elearner.subject.service.SubjectService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/subjects")
public class SubjectController {

    private final SubjectService subjectService;

    public SubjectController(SubjectService subjectService) {
        this.subjectService = subjectService;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public SubjectResponse createSubject(@Valid @RequestBody CreateSubjectRequest request) {
        return subjectService.createSubject(request);
    }

    @GetMapping
    public List<SubjectResponse> listSubjects(@RequestParam Long accountId) {
        return subjectService.listSubjects(accountId);
    }

    @GetMapping("/{id}")
    public SubjectResponse getSubject(@PathVariable Long id, @RequestParam Long accountId) {
        return subjectService.getSubject(accountId, id);
    }

    @PutMapping("/{id}")
    public SubjectResponse updateSubject(@PathVariable Long id, @RequestParam Long accountId,
                                         @Valid @RequestBody UpdateSubjectRequest request) {
        return subjectService.updateSubject(accountId, id, request);
    }

    @PutMapping("/{id}/weighting")
    public SubjectResponse updateSubjectWeighting(@PathVariable Long id, @RequestParam Long accountId,
                                                  @Valid @RequestBody SubjectWeightingRequest request) {
        var caller = AuthContext.get();
        if (caller.role() == Role.ADMIN && !accountId.equals(caller.accountId())) {
            throw new ApiException("You can only change weighting for your own school", HttpStatus.FORBIDDEN);
        }
        return subjectService.updateWeighting(accountId, id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSubject(@PathVariable Long id, @RequestParam Long accountId) {
        subjectService.deleteSubject(accountId, id);
    }

    @GetMapping("/{id}/topics")
    public SubjectTopicsResponse getSubjectTopics(@PathVariable Long id, @RequestParam Long accountId,
                                                  @RequestParam(required = false) Long gradeId) {
        return subjectService.getSubjectTopics(accountId, id, gradeId);
    }
}
