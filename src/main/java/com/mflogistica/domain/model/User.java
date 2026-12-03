package com.mflogistica.domain.model;

public record User(
        Long id,
        String username,
        String password,
        String fullName,
        String role,
        String firstNames,
        String surnames,
        String documentType,
        String documentNumber,
        String status
) {

    public User(Long id, String username, String password, String fullName, String role) {
        this(id, username, password, fullName, role, null, null, null, null, "ACTIVO");
    }
}
