package com.cartati.acquereur.exception;

import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.web.context.request.WebRequest;
import org.slf4j.*;

@RestControllerAdvice
public class Errors extends ResponseEntityExceptionHandler {
    public static ProblemDetail problem(HttpStatusCode status, String code) {
        var problem = ProblemDetail.forStatus(status);
        problem.setProperty("code", code);
        String id = MDC.get("transactionId");
        if (id != null) problem.setProperty("transactionId", id);
        return problem;
    }

    @ExceptionHandler(BusinessException.class)
    ProblemDetail business(BusinessException e) {
        return problem(e.status, e.getMessage());
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
                                                               HttpStatusCode status, WebRequest request) {
        return new ResponseEntity<>(problem(status, status.value() == 400 ? "VALIDATION_ERROR" : "HTTP_ERROR"),
                headers, status);
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail unexpected(Exception e) {
        LoggerFactory.getLogger(Errors.class).error("Erreur interne {}", e.getClass().getSimpleName());
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR");
    }
}
