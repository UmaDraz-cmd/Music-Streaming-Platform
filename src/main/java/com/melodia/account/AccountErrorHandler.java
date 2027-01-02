package com.melodia.account;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import com.melodia.common.dto.ApiError;

/** Sends refused account REST requests back as an {@link ApiError}, without catching HTML page controllers. */
@RestControllerAdvice(annotations = RestController.class, basePackageClasses = AccountErrorHandler.class)
public class AccountErrorHandler extends ResponseEntityExceptionHandler {

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        FieldError firstError = ex.getBindingResult().getFieldError();
        String message = firstError != null ? firstError.getDefaultMessage() : "Invalid request";
        return new ResponseEntity<>(new ApiError(status.value(), message), headers, status);
    }

    @Override
    protected ResponseEntity<Object> createResponseEntity(Object body, HttpHeaders headers, HttpStatusCode status,
            WebRequest request) {
        String message = body instanceof ProblemDetail problem ? problem.getDetail() : null;
        return new ResponseEntity<>(new ApiError(status.value(), message), headers, status);
    }
}
