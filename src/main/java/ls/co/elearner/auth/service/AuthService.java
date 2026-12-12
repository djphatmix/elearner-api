package ls.co.elearner.auth.service;

import ls.co.elearner.auth.dto.LoginRequest;
import ls.co.elearner.auth.dto.LoginResponse;

public interface AuthService {

    LoginResponse login(LoginRequest request);
}
