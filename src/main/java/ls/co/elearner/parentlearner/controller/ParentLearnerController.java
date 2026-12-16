package ls.co.elearner.parentlearner.controller;

import ls.co.elearner.auth.security.AuthContext;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.learner.dto.LearnerListItemResponse;
import ls.co.elearner.learner.mapper.LearnerMapper;
import ls.co.elearner.parentlearner.service.ParentLearnerService;
import ls.co.elearner.profile.enums.Role;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/parents")
public class ParentLearnerController {

    private final ParentLearnerService parentLearnerService;

    public ParentLearnerController(ParentLearnerService parentLearnerService) {
        this.parentLearnerService = parentLearnerService;
    }

    @GetMapping("/me/children")
    public List<LearnerListItemResponse> myChildren() {
        Long profileId = currentProfileId();
        return parentLearnerService.listChildren(profileId).stream()
                .map(LearnerMapper::toListItemResponse)
                .toList();
    }

    @GetMapping("/{parentProfileId}/children")
    public List<LearnerListItemResponse> childrenOf(@PathVariable Long parentProfileId) {
        var user = AuthContext.get();
        boolean isAdmin = user != null
                && (user.role() == Role.ADMIN || user.role() == Role.SUPER_ADMIN);
        boolean isSelf = user != null && parentProfileId.equals(user.profileId());
        if (!isAdmin && !isSelf) {
            throw new ApiException("Forbidden", HttpStatus.FORBIDDEN);
        }
        return parentLearnerService.listChildren(parentProfileId).stream()
                .map(LearnerMapper::toListItemResponse)
                .toList();
    }

    @PostMapping("/{parentProfileId}/children/{learnerId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void linkChild(@PathVariable Long parentProfileId, @PathVariable Long learnerId) {
        parentLearnerService.linkChild(parentProfileId, learnerId);
    }

    @DeleteMapping("/{parentProfileId}/children/{learnerId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unlinkChild(@PathVariable Long parentProfileId, @PathVariable Long learnerId) {
        parentLearnerService.unlinkChild(parentProfileId, learnerId);
    }

    private Long currentProfileId() {
        var user = AuthContext.get();
        if (user == null) {
            throw new ApiException("Not authenticated", HttpStatus.UNAUTHORIZED);
        }
        return user.profileId();
    }
}
