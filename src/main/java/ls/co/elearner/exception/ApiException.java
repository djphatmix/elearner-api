package ls.co.elearner.exception;

import org.springframework.http.HttpStatus;

/** An API-level exception with a message safe to send to the browser. */
public class ApiException extends BusinessRuleException {
    public ApiException(String message, HttpStatus httpStatus) {
        super(httpStatus, message);
    }
}
