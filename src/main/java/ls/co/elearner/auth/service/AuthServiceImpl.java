package ls.co.elearner.auth.service;

import ls.co.elearner.auth.dto.LoginRequest;
import ls.co.elearner.auth.dto.LoginResponse;
import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.auth.security.JwtTokenService;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.profile.repository.ProfileRepository;
import ls.co.elearner.account.enums.AccountStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthServiceImpl implements AuthService {

    private final ProfileRepository profileRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;

    public AuthServiceImpl(ProfileRepository profileRepository,
                           PasswordEncoder passwordEncoder,
                           JwtTokenService jwtTokenService) {
        this.profileRepository = profileRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
    }

    @Override
    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        Profile profile = profileRepository.findByEmailAddressIgnoreCase(request.emailAddress())
                .orElseThrow(() -> new BadCredentialsException("Invalid email address or password"));
        if (profile.getPasswordHash() == null
                || !passwordEncoder.matches(request.password(), profile.getPasswordHash())) {
            throw new BadCredentialsException("Invalid email address or password");
        }
        if (profile.getStatus() != AccountStatus.ACTIVE) {
            throw new BadCredentialsException("Profile is suspended");
        }
        Long accountId = profile.getAccount() == null ? null : profile.getAccount().getId();
        AuthenticatedUser user = new AuthenticatedUser(
                profile.getId(), accountId, profile.getEmailAddress(), profile.getRole());
        String token = jwtTokenService.issue(user);
        return new LoginResponse(token, profile.getId(), accountId, profile.getEmailAddress(), profile.getRole());
    }
}
