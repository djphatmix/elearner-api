package ls.co.elearner.auth.service;

import ls.co.elearner.auth.dto.ChangePasswordRequest;
import ls.co.elearner.auth.dto.LoginRequest;
import ls.co.elearner.auth.dto.LoginResponse;
import ls.co.elearner.auth.dto.LoginResult;
import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.auth.security.JwtTokenService;
import ls.co.elearner.account.entity.Account;
import ls.co.elearner.account.enums.AccountStatus;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.profile.service.ProfileService;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthServiceImpl implements AuthService {

    private final ProfileService profileService;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;

    public AuthServiceImpl(ProfileService profileService,
                           PasswordEncoder passwordEncoder,
                           JwtTokenService jwtTokenService) {
        this.profileService = profileService;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
    }

    @Override
    @Transactional
    public LoginResult login(LoginRequest request) {
        Profile profile = profileService.findByEmailAddress(request.emailAddress())
                .orElseThrow(() -> new BadCredentialsException("Invalid email address or password"));
        if (profile.getPassword() == null
                || !passwordEncoder.matches(request.password(), profile.getPassword())) {
            throw new BadCredentialsException("Invalid email address or password");
        }
        boolean firstLogin = false;
        if (profile.getStatus() == AccountStatus.PENDING) {
            boolean tempValid = profile.isMustChangePassword()
                    && profile.getPasswordExpiresAt() != null
                    && profile.getPasswordExpiresAt().isAfter(Instant.now());
            if (!tempValid) {
                throw new BadCredentialsException("Invalid email address or password");
            }
            firstLogin = true;
        } else if (profile.getStatus() != AccountStatus.ACTIVE) {
            throw new BadCredentialsException("Profile is suspended");
        } else {
            firstLogin = profile.isMustChangePassword();
        }
        recordLogin(profile);
        return issueSession(profile, firstLogin);
    }

    @Override
    @Transactional
    public LoginResult changePassword(AuthenticatedUser caller, ChangePasswordRequest request) {
        if (!request.newPassword().equals(request.confirmPassword())) {
            throw new ApiException("Passwords do not match", HttpStatus.BAD_REQUEST);
        }
        Profile profile = profileService.getProfile(caller.profileId());
        if (profile.getStatus() == AccountStatus.PENDING && !profile.isMustChangePassword()) {
            throw new ApiException("Password change not required", HttpStatus.BAD_REQUEST);
        }
        profile.setPassword(passwordEncoder.encode(request.newPassword()));
        profile.setMustChangePassword(false);
        profile.setPasswordExpiresAt(null);
        profile.setStatus(AccountStatus.ACTIVE);
        profileService.saveProfile(profile);
        return issueSession(profile, false);
    }

    private void recordLogin(Profile profile) {
        profile.setLastLogin(Instant.now());
        profileService.saveProfile(profile);
    }

    private LoginResult issueSession(Profile profile, boolean mustChangePassword) {
        Account account = profile.getAccount();
        Long accountId = account == null ? null : account.getId();
        AuthenticatedUser user = new AuthenticatedUser(
                profile.getId(), accountId, profile.getEmailAddress(), profile.getRole());
        String token = jwtTokenService.issue(user, mustChangePassword);
        return new LoginResult(token, new LoginResponse(profile.getId(), accountId,
                profile.getFirstName(), profile.getLastName(), profile.getEmailAddress(), profile.getRole(),
                mustChangePassword, token));
    }
}
