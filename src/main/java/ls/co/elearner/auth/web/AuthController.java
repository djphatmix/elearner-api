package ls.co.elearner.auth.web;

import jakarta.validation.Valid;
import ls.co.elearner.auth.dto.ChangePasswordRequest;
import ls.co.elearner.auth.dto.LoginRequest;
import ls.co.elearner.auth.dto.LoginResponse;
import ls.co.elearner.auth.dto.LoginResult;
import ls.co.elearner.auth.security.AuthContext;
import ls.co.elearner.auth.service.AuthService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request).response();
    }

    @PostMapping("/change-password")
    public LoginResponse changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        return authService.changePassword(AuthContext.get(), request).response();
    }

    @PostMapping("/logout")
    public void logout() {
    }
}
