package com.bitsbids.config;

import com.bitsbids.dto.ErrorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgument(IllegalArgumentException ex) {
        String msg = ex.getMessage() != null ? ex.getMessage() : "";
        String code;
        HttpStatus status;

        if (msg.contains("Bid amount must be")) {
            code = "INVALID_BID_AMOUNT";
            status = HttpStatus.BAD_REQUEST;
        } else if (msg.contains("Bidding deadline")) {
            code = "INVALID_DEADLINE";
            status = HttpStatus.BAD_REQUEST;
        } else {
            code = "BAD_REQUEST";
            status = HttpStatus.BAD_REQUEST;
        }

        return ResponseEntity.status(status).body(new ErrorResponse(code, msg));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ErrorResponse> handleIllegalState(IllegalStateException ex) {
        String msg = ex.getMessage() != null ? ex.getMessage() : "";
        String code;
        HttpStatus status;

        if (msg.contains("Insufficient BITScoin balance")) {
            code = "INSUFFICIENT_BALANCE";
            status = HttpStatus.CONFLICT;
        } else if (msg.contains("Only BITS email addresses are allowed")) {
            code = "INVALID_EMAIL_DOMAIN";
            status = HttpStatus.UNAUTHORIZED;
        } else if (msg.contains("cannot bid on their own")) {
            code = "FORBIDDEN";
            status = HttpStatus.FORBIDDEN;
        } else if (msg.contains("Only the seller")) {
            code = "FORBIDDEN";
            status = HttpStatus.FORBIDDEN;
        } else {
            code = "CONFLICT";
            status = HttpStatus.CONFLICT;
        }

        return ResponseEntity.status(status).body(new ErrorResponse(code, msg));
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<ErrorResponse> handleRuntime(RuntimeException ex) {
        String msg = ex.getMessage() != null ? ex.getMessage() : "";

        if (msg.toLowerCase().contains("not found")) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ErrorResponse("NOT_FOUND", msg));
        }

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorResponse("INTERNAL_ERROR", msg));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneric(Exception ex) {
        String msg = ex.getMessage() != null ? ex.getMessage() : "An unexpected error occurred";
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorResponse("INTERNAL_ERROR", msg));
    }
}
