package com.ecommerce.textsql.api;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Collections;
import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(QueryException.class)
    public ResponseEntity<Map<String, String>> handleQuery(QueryException ex) {
        return ResponseEntity.status(ex.getStatus())
                .body(Collections.singletonMap("detail", ex.getMessage()));
    }
}
