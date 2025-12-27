package com.justword.auth.enums;

public enum LoginType {
    USER,
    ADMIN;

    public static LoginType from(String type) {
        if (type == null || type.isEmpty()) {
            return USER;
        }
        try {
            return LoginType.valueOf(type.toUpperCase());
        } catch (IllegalArgumentException e) {
            return USER;
        }
    }
}










