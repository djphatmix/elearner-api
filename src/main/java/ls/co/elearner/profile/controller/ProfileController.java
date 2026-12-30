package ls.co.elearner.profile.controller;

import jakarta.validation.Valid;
import ls.co.elearner.account.dto.FirstAdministratorRequest;
import ls.co.elearner.account.entity.Account;
import ls.co.elearner.account.service.AccountService;
import ls.co.elearner.auth.security.AuthContext;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.profile.dto.CreateProfileRequest;
import ls.co.elearner.profile.dto.CreatedProfileResponse;
import ls.co.elearner.profile.dto.ProfilePageResponse;
import ls.co.elearner.profile.dto.ProfileResponse;
import ls.co.elearner.profile.dto.UpdateProfileRequest;
import ls.co.elearner.profile.dto.UpdateProfileRoleRequest;
import ls.co.elearner.profile.dto.UpdateProfileStatusRequest;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.profile.enums.Role;
import ls.co.elearner.profile.mapper.ProfileMapper;
import ls.co.elearner.profile.service.ProfileService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.time.Instant;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/profiles")
public class ProfileController {

    private final AccountService accountService;
    private final ProfileService profileService;

    public ProfileController(AccountService accountService, ProfileService profileService) {
        this.accountService = accountService;
        this.profileService = profileService;
    }

    @PostMapping
    public ResponseEntity<CreatedProfileResponse> createProfile(@Valid @RequestBody CreateProfileRequest request) {
        var caller = AuthContext.get();
        if (caller.role() == Role.ADMIN) {
            if (!request.accountId().equals(caller.accountId())) {
                throw new ApiException("You can only create users for your own school", HttpStatus.FORBIDDEN);
            }
            if (request.role() == Role.SUPER_ADMIN) {
                throw new ApiException("Admins cannot create super admins", HttpStatus.FORBIDDEN);
            }
        }
        profileService.checkIfEmailAddressAlreadyExists(request.emailAddress());
        Account account = accountService.getAccount(request.accountId());
        profileService.checkIfIdentificationNumberAlreadyExists(account.getId(), request.identificationNumber());

        FirstAdministratorRequest administrator = new FirstAdministratorRequest(
                request.firstName(),
                request.lastName(),
                request.contactNumber(),
                request.emailAddress(),
                request.identificationType(),
                request.identificationNumber());
        Profile profile = profileService.createProfile(account, administrator, request.role(), Instant.now(), request.dateOfBirth());

        return ResponseEntity.created(URI.create("/api/profiles/" + profile.getId()))
                .body(new CreatedProfileResponse(profile.getId()));
    }

    @GetMapping
    public ProfilePageResponse getProfiles(
            @RequestParam Long accountId,
            @RequestParam(defaultValue = "ADMIN") Role role,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return ProfileMapper.toPageResponse(
                profileService.getProfilesByAccountAndRole(accountId, role, pageable));
    }

    @GetMapping("/all")
    public ProfilePageResponse getAllProfiles(
            @RequestParam Long accountId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String search) {
        var caller = AuthContext.get();
        if (caller.role() == Role.ADMIN && !accountId.equals(caller.accountId())) {
            throw new ApiException("You can only view users of your own school", HttpStatus.FORBIDDEN);
        }
        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return ProfileMapper.toPageResponse(profileService.searchProfilesByAccount(accountId, search, pageable));
    }

    @GetMapping("/by-email")
    public ResponseEntity<ProfileResponse> getProfileByEmail(
            @RequestParam Long accountId,
            @RequestParam String emailAddress,
            @RequestParam(defaultValue = "PARENT") Role role) {
        var caller = AuthContext.get();
        if (caller.role() == Role.ADMIN && !accountId.equals(caller.accountId())) {
            throw new ApiException("You can only view users of your own school", HttpStatus.FORBIDDEN);
        }
        return profileService.findByEmailAddress(emailAddress.trim())
                .filter(profile -> profile.getAccount().getId().equals(accountId) && profile.getRole() == role)
                .map(ProfileMapper::toResponse)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @GetMapping("/{id}")
    public ProfileResponse getProfile(@PathVariable Long id) {
        var profile = profileService.getProfile(id);
        checkAdminCanManage(profile);
        return ProfileMapper.toResponse(profile);
    }

    @PutMapping("/{id}/status")
    public ProfileResponse updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateProfileStatusRequest request) {
        checkAdminCanManage(profileService.getProfile(id));
        return ProfileMapper.toResponse(profileService.updateProfileStatus(id, request.status()));
    }

    @PostMapping("/{id}/temporary-password")
    public ResponseEntity<Void> resendTemporaryPassword(@PathVariable Long id) {
        checkAdminCanManage(profileService.getProfile(id));
        profileService.resendTemporaryPassword(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/role")
    public ProfileResponse updateRole(
            @PathVariable Long id,
            @Valid @RequestBody UpdateProfileRoleRequest request) {
        var target = profileService.getProfile(id);
        checkAdminCanManage(target);
        var caller = AuthContext.get();
        if (caller.role() == Role.ADMIN && request.role() == Role.ADMIN && !caller.profileId().equals(id)) {
            throw new ApiException("Admins can only assign the teacher, parent or learner roles", HttpStatus.FORBIDDEN);
        }
        return ProfileMapper.toResponse(profileService.updateProfileRole(id, request.role()));
    }

    @PutMapping("/{id}")
    public ProfileResponse updateProfile(
            @PathVariable Long id,
            @Valid @RequestBody UpdateProfileRequest request) {
        checkAdminCanManage(profileService.getProfile(id));
        return ProfileMapper.toResponse(profileService.updateProfile(
                id,
                request.firstName(),
                request.lastName(),
                request.contactNumber(),
                request.emailAddress(),
                request.dateOfBirth()));
    }

    private void checkAdminCanManage(Profile target) {
        var caller = AuthContext.get();
        if (caller.role() != Role.ADMIN) {
            return;
        }
        if (!target.getAccount().getId().equals(caller.accountId())) {
            throw new ApiException("You can only manage users of your own school", HttpStatus.FORBIDDEN);
        }
        if (target.getRole() == Role.SUPER_ADMIN) {
            throw new ApiException("Admins cannot manage super admins", HttpStatus.FORBIDDEN);
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProfile(@PathVariable Long id) {
        profileService.deleteProfileById(id);
        return ResponseEntity.noContent().build();
    }
}
