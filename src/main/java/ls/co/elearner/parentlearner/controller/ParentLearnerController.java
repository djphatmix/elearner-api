package ls.co.elearner.parentlearner.controller;

import ls.co.elearner.auth.security.AuthContext;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.learner.dto.LearnerListItemResponse;
import ls.co.elearner.learner.repository.LearnerRepository;
import ls.co.elearner.learner.mapper.LearnerMapper;
import ls.co.elearner.parentlearner.service.ParentLearnerService;
import ls.co.elearner.profile.enums.Role;
import ls.co.elearner.profile.repository.ProfileRepository;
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
    private final ProfileRepository profileRepository;
    private final LearnerRepository learnerRepository;

    public ParentLearnerController(ParentLearnerService parentLearnerService,
                                   ProfileRepository profileRepository,
                                   LearnerRepository learnerRepository) {
        this.parentLearnerService = parentLearnerService;
        this.profileRepository = profileRepository;
        this.learnerRepository = learnerRepository;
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
        requireAdminOfSameSchool(parentProfileId, learnerId);
        parentLearnerService.linkChild(parentProfileId, learnerId);
    }

    @DeleteMapping("/{parentProfileId}/children/{learnerId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unlinkChild(@PathVariable Long parentProfileId, @PathVariable Long learnerId) {
        requireAdminOfSameSchool(parentProfileId, learnerId);
        parentLearnerService.unlinkChild(parentProfileId, learnerId);
    }

    private void requireAdminOfSameSchool(Long parentProfileId, Long learnerId) {
        var caller = AuthContext.get();
        if (caller == null || caller.role() != Role.ADMIN) {
            return;
        }
        var parent = profileRepository.findById(parentProfileId)
                .orElseThrow(() -> new ApiException("Parent profile not found", HttpStatus.NOT_FOUND));
        var learner = learnerRepository.findById(learnerId)
                .orElseThrow(() -> new ApiException("Learner not found", HttpStatus.NOT_FOUND));
        var parentAccountId = parent.getAccount().getId();
        var learnerAccountId = learner.getProfile().getAccount().getId();
        if (!caller.accountId().equals(parentAccountId) || !caller.accountId().equals(learnerAccountId)) {
            throw new ApiException("You can only link users of your own school", HttpStatus.FORBIDDEN);
        }
    }

    private Long currentProfileId() {
        var user = AuthContext.get();
        if (user == null) {
            throw new ApiException("Not authenticated", HttpStatus.UNAUTHORIZED);
        }
        return user.profileId();
    }
}
