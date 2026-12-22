package com.aizen.Bank_Management_Practice.exception;

import java.util.Map;

public class ErrorResponse {

    private String message;
    private int status;
    private Map<String, String> errors;

    // For normal exceptions
    public ErrorResponse(String message, int status) {
        this.message = message;
        this.status = status;
    }

    // For validation exceptions
    public ErrorResponse(String message, int status, Map<String, String> errors) {
        this.message = message;
        this.status = status;
        this.errors = errors;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public Map<String, String> getErrors() {
        return errors;
    }

    public void setErrors(Map<String, String> errors) {
        this.errors = errors;
    }
}