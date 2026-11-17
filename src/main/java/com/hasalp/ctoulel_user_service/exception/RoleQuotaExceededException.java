package com.hasalp.ctoulel_user_service.exception;

public class RoleQuotaExceededException extends RuntimeException {
    public RoleQuotaExceededException(String message) {
        super(message);
    }
}
