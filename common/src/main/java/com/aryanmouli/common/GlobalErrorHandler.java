package com.aryanmouli.common;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import java.util.stream.Collectors;
/** Shared advice: every failure leaves as an ApiError with the request id attached. */
@RestControllerAdvice
public class GlobalErrorHandler {
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiError> api(ApiException e, HttpServletRequest req) {
        return body(e.status(), e.getMessage(), req);
    }
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> validation(MethodArgumentNotValidException e, HttpServletRequest req) {
        String msg = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + " " + f.getDefaultMessage()).collect(Collectors.joining("; "));
        return body(HttpStatus.BAD_REQUEST, msg, req);
    }
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> other(Exception e, HttpServletRequest req) {
        return body(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected error: " + e.getMessage(), req);
    }
    private ResponseEntity<ApiError> body(HttpStatus s, String msg, HttpServletRequest req) {
        Object rid = req.getAttribute(RequestIdFilter.ATTRIBUTE);
        return ResponseEntity.status(s).body(ApiError.of(s.value(), s.getReasonPhrase(), msg,
                req.getRequestURI(), rid == null ? null : rid.toString()));
    }
}
