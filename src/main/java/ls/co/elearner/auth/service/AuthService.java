package ls.co.elearner.auth.service;

import ls.co.elearner.auth.dto.ChangePasswordRequest;
import ls.co.elearner.auth.dto.LoginRequest;
import ls.co.elearner.auth.dto.LoginResult;
import ls.co.elearner.auth.security.AuthenticatedUser;

public interface AuthService {

    LoginResult login(LoginRequest request);

    LoginResult changePassword(AuthenticatedUser caller, ChangePasswordRequest request);
}
