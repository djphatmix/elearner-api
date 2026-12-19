package ls.co.elearner.auth.web;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import ls.co.elearner.auth.dto.ChangePasswordRequest;
import ls.co.elearner.auth.dto.LoginRequest;
import ls.co.elearner.auth.dto.LoginResponse;
import ls.co.elearner.auth.dto.LoginResult;
import ls.co.elearner.auth.security.AuthContext;
import ls.co.elearner.auth.security.AuthCookies;
import ls.co.elearner.auth.service.AuthService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final Duration tokenTtl;

    public AuthController(AuthService authService,
                          @Value("${app.jwt.expiry-hours}") long expiryHours) {
        this.authService = authService;
        this.tokenTtl = Duration.ofHours(expiryHours);
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request, HttpServletResponse response) {
        LoginResult result = authService.login(request);
        response.addHeader(HttpHeaders.SET_COOKIE, AuthCookies.issue(result.token(), tokenTtl).toString());
        return result.response();
    }

    @PostMapping("/change-password")
    public LoginResponse changePassword(@Valid @RequestBody ChangePasswordRequest request,
                                        HttpServletResponse response) {
        LoginResult result = authService.changePassword(AuthContext.get(), request);
        response.addHeader(HttpHeaders.SET_COOKIE, AuthCookies.issue(result.token(), tokenTtl).toString());
        return result.response();
    }

    @PostMapping("/logout")
    public void logout(HttpServletResponse response) {
        response.addHeader(HttpHeaders.SET_COOKIE, AuthCookies.clear().toString());
    }
}
