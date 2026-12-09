package ls.co.elearner.exception;

import org.springframework.http.HttpStatus;

/** A request that breaks a business rule, with a message that is safe to send to the browser. */
public class BusinessRuleException extends RuntimeException {

    private final HttpStatus httpStatus;

    public BusinessRuleException(HttpStatus httpStatus, String message) {
        super(message);
        this.httpStatus = httpStatus;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }
}
