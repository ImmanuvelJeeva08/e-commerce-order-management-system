package com.example.aicustomersupportservice.dto;

public class APIResponse<T> {
    String message;
    T data;

    public APIResponse(String message, T data) {
        this.message = message;
        this.data = data;
    }

    public T getData() {
        return data;
    }

    public String getMessage() {
        return message;
    }
}
