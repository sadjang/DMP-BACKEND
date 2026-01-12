package com.campost.dmp.facturation.controller;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.util.HashMap;
import java.util.Map;

@ControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private Map<String, Object> payload(String error, Throwable ex) {
        Map<String, Object> m = new HashMap<>();
        m.put("error", error);
        if (ex != null) {
            m.put("exception", ex.getClass().getSimpleName());
            m.put("message", ex.getMessage() == null ? "" : ex.getMessage());
            Throwable c = ex.getCause();
            String cause = c == null ? null : c.getMessage();
            m.put("cause", cause == null ? "" : cause);
        }
        return m;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<?> handleValidation(MethodArgumentNotValidException ex) {
        log.warn("Validation failed", ex);
        return ResponseEntity.badRequest().body(payload("VALIDATION_FAILED", ex));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<?> handleConstraint(DataIntegrityViolationException ex) {
        log.error("Constraint violation", ex);
        return ResponseEntity.status(HttpStatus.CONFLICT).body(payload("CONSTRAINT_VIOLATION", ex));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<?> handleAny(Exception ex) {
        log.error("Unhandled error", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(payload("INTERNAL_ERROR", ex));
    }
}
