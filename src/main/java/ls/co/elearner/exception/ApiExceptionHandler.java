package ls.co.elearner.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import java.util.Map;

/** Every error leaves as {"status":"error","message":"..."} with a message that is safe to show. */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger logger = LoggerFactory.getLogger(ApiExceptionHandler.class);

    private final String maximumUploadFileSize;

    public ApiExceptionHandler(@Value("${spring.servlet.multipart.max-file-size}") String maximumUploadFileSize) {
        this.maximumUploadFileSize = maximumUploadFileSize;
    }

    @ExceptionHandler(IngestException.class)
    ResponseEntity<Map<String, Object>> handleIngestException(IngestException ingestException) {
        return buildErrorResponse(ingestException.getHttpStatus(), ingestException.getMessage());
    }

    @ExceptionHandler(BusinessRuleException.class)
    ResponseEntity<Map<String, Object>> handleBusinessRuleViolation(BusinessRuleException businessRuleException) {
        return buildErrorResponse(businessRuleException.getHttpStatus(), businessRuleException.getMessage());
    }

    /** The first invalid field's message, so the browser shows a sentence it can use. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Map<String, Object>> handleInvalidRequestBody(MethodArgumentNotValidException validationException) {
        String message = validationException.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(FieldError::getDefaultMessage)
                .orElse("The request is not valid");
        return buildErrorResponse(HttpStatus.BAD_REQUEST, message);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    ResponseEntity<Map<String, Object>> handleMethodNotSupported() {
        return buildErrorResponse(HttpStatus.METHOD_NOT_ALLOWED, "That method is not supported here");
    }

    /** An address the API does not have, for example the browser is newer than the running server (restart it). */
    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<Map<String, Object>> handleUnknownAddress() {
        return buildErrorResponse(HttpStatus.NOT_FOUND, "The service does not have that address. Restart the API if it was started before an update.");
    }

    @ExceptionHandler(BadCredentialsException.class)
    ResponseEntity<Map<String, Object>> handleBadCredentials(BadCredentialsException badCredentialsException) {
        return buildErrorResponse(HttpStatus.UNAUTHORIZED, badCredentialsException.getMessage());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ResponseEntity<Map<String, Object>> handleUploadTooLarge() {
        return buildErrorResponse(HttpStatus.PAYLOAD_TOO_LARGE,
                "That file is too large (the limit is " + maximumUploadFileSize.replaceAll("(?<=\\d)(?=\\p{Alpha})", " ") + ")");
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    ResponseEntity<Map<String, Object>> handleMissingParameter(MissingServletRequestParameterException missingParameterException) {
        return buildErrorResponse(HttpStatus.BAD_REQUEST, missingParameterException.getParameterName() + " is required");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<Map<String, Object>> handleWrongParameterType(MethodArgumentTypeMismatchException typeMismatchException) {
        return buildErrorResponse(HttpStatus.BAD_REQUEST, typeMismatchException.getName() + " has the wrong type");
    }

    @ExceptionHandler({MissingServletRequestPartException.class, HttpMessageNotReadableException.class})
    ResponseEntity<Map<String, Object>> handleUnreadableRequest() {
        return buildErrorResponse(HttpStatus.BAD_REQUEST, "The request could not be read");
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    ResponseEntity<Map<String, Object>> handleUnsupportedMediaType() {
        return buildErrorResponse(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Unsupported content type");
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Map<String, Object>> handleUnexpectedException(Exception unexpectedException) {
        logger.error("Unexpected error", unexpectedException);
        return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "The server could not complete this request. Please try again, and contact support if it keeps happening.");
    }

    private static ResponseEntity<Map<String, Object>> buildErrorResponse(HttpStatus httpStatus, String message) {
        return ResponseEntity.status(httpStatus).body(Map.of("status", "error", "message", message));
    }
}
