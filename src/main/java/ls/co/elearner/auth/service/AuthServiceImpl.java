package ls.co.elearner.auth.service;

import ls.co.elearner.auth.dto.LoginRequest;
import ls.co.elearner.auth.dto.LoginResponse;
import ls.co.elearner.auth.dto.LoginResult;
import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.auth.security.JwtTokenService;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.profile.service.ProfileService;
import ls.co.elearner.account.enums.AccountStatus;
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
    @Transactional(readOnly = true)
    public LoginResult login(LoginRequest request) {
        Profile profile = profileService.findByEmailAddress(request.emailAddress())
                .orElseThrow(() -> new BadCredentialsException("Invalid email address or password"));
        if (profile.getPassword() == null
                || !passwordEncoder.matches(request.password(), profile.getPassword())) {
            throw new BadCredentialsException("Invalid email address or password");
        }
        if (profile.getStatus() != AccountStatus.ACTIVE) {
            throw new BadCredentialsException("Profile is suspended");
        }
        Long accountId = profile.getAccount() == null ? null : profile.getAccount().getId();
        AuthenticatedUser user = new AuthenticatedUser(
                profile.getId(), accountId, profile.getEmailAddress(), profile.getRole());
        String token = jwtTokenService.issue(user);
        return new LoginResult(token, new LoginResponse(profile.getId(), accountId,
                profile.getFirstName(), profile.getLastName(), profile.getEmailAddress(), profile.getRole()));
    }
}
