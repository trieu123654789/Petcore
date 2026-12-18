package com.petcore.exception;

public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
    public ResourceNotFoundException(String resource, Long id) {
        super(resource + " không tìm thấy với ID: " + id);
    }
    public ResourceNotFoundException(String resource, String code) {
        super(resource + " không tìm thấy với code: " + code);
    }
}
