package com.bitsbids.dto;

import java.time.Instant;

public class ErrorResponse {

    private ErrorBody error;

    public ErrorResponse() {}

    public ErrorResponse(String code, String message) {
        this.error = new ErrorBody(code, message, Instant.now().toString());
    }

    public ErrorBody getError() {
        return error;
    }

    public void setError(ErrorBody error) {
        this.error = error;
    }

    public static class ErrorBody {
        private String code;
        private String message;
        private String timestamp;

        public ErrorBody() {}

        public ErrorBody(String code, String message, String timestamp) {
            this.code = code;
            this.message = message;
            this.timestamp = timestamp;
        }

        public String getCode() { return code; }
        public void setCode(String code) { this.code = code; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public String getTimestamp() { return timestamp; }
        public void setTimestamp(String timestamp) { this.timestamp = timestamp; }
    }
}
