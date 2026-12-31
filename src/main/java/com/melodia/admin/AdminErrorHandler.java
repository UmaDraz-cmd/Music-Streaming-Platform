package com.melodia.admin;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import com.melodia.common.dto.ApiError;

/** Sends refused admin requests back as an ApiError, so the page can show the reason. */
@RestControllerAdvice(basePackageClasses = AdminErrorHandler.class)
public class AdminErrorHandler extends ResponseEntityExceptionHandler {

    @Override
    protected ResponseEntity<Object> createResponseEntity(Object body, HttpHeaders headers, HttpStatusCode status,
            WebRequest request) {
        String message = body instanceof ProblemDetail problem ? problem.getDetail() : null;
        return new ResponseEntity<>(new ApiError(status.value(), message), headers, status);
    }
}
