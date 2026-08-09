package com.ajay.travelbooking.search;

import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.net.URI;

@RestControllerAdvice
class ApiExceptionHandler {

    private static final URI VALIDATION_ERROR = URI.create("https://travel.example/problems/validation-error");

    @ExceptionHandler({
            ConstraintViolationException.class,
            IllegalArgumentException.class,
            MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class
    })
    ProblemDetail validationError(Exception exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                safeDetail(exception));
        problem.setType(VALIDATION_ERROR);
        problem.setTitle("Request validation failed");
        return problem;
    }

    private static String safeDetail(Exception exception) {
        if (exception instanceof ConstraintViolationException violation) {
            return violation.getConstraintViolations().stream()
                    .map(item -> item.getPropertyPath() + ": " + item.getMessage())
                    .sorted()
                    .findFirst()
                    .orElse("The request is invalid");
        }
        if (exception instanceof MissingServletRequestParameterException missing) {
            return "Required parameter is missing: " + missing.getParameterName();
        }
        if (exception instanceof MethodArgumentTypeMismatchException mismatch) {
            return "Parameter has an invalid value: " + mismatch.getName();
        }
        return exception.getMessage() == null ? "The request is invalid" : exception.getMessage();
    }
}
