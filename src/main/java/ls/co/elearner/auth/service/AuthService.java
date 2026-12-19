package ls.co.elearner.auth.service;

import ls.co.elearner.auth.dto.LoginRequest;
import ls.co.elearner.auth.dto.LoginResult;

public interface AuthService {

    LoginResult login(LoginRequest request);
}
