package com.example.documentshare.model;

public record Category(
        long id,
        String name,
        String description,
        int documentCount
) {
}
