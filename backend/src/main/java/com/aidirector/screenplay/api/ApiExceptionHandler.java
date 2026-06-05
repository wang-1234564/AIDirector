package com.aidirector.screenplay.api;

import com.aidirector.screenplay.api.dto.ApiErrorResponse;
import com.aidirector.screenplay.service.ConversionNotFoundException;
import com.aidirector.screenplay.service.InvalidConversionRequestException;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.List;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(InvalidConversionRequestException.class)
    ResponseEntity<ApiErrorResponse> handleInvalidConversion(InvalidConversionRequestException ex) {
        return ResponseEntity.badRequest().body(new ApiErrorResponse("INVALID_CONVERSION_REQUEST", ex.getMessage(), List.of()));
    }

    @ExceptionHandler(ConversionNotFoundException.class)
    ResponseEntity<ApiErrorResponse> handleNotFound(ConversionNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ApiErrorResponse("CONVERSION_NOT_FOUND", ex.getMessage(), List.of()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        List<String> details = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .toList();
        return ResponseEntity.badRequest().body(new ApiErrorResponse("VALIDATION_ERROR", "请求参数不合法", details));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    ResponseEntity<ApiErrorResponse> handleConstraint(ConstraintViolationException ex) {
        List<String> details = ex.getConstraintViolations().stream()
                .map(violation -> violation.getPropertyPath() + ": " + violation.getMessage())
                .toList();
        return ResponseEntity.badRequest().body(new ApiErrorResponse("VALIDATION_ERROR", "请求参数不合法", details));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiErrorResponse> handleUnexpected(Exception ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ApiErrorResponse("INTERNAL_ERROR", "服务器处理失败", List.of(ex.getMessage())));
    }
}
