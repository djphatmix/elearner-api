package ls.co.elearner.exception;

import org.springframework.http.HttpStatus;

/** A failure whose message is safe to send to the browser. */
public class IngestException extends RuntimeException {

    private final HttpStatus httpStatus;

    public IngestException(HttpStatus httpStatus, String message) {
        super(message);
        this.httpStatus = httpStatus;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }
}
