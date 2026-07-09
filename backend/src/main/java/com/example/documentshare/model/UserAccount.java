package com.example.documentshare.model;

public record UserAccount(
        long id,
        String username,
        Role role,
        boolean enabled
) {
}
