package com.example.documentshare.model;

import java.time.LocalDateTime;

public record DocumentResource(
        long id,
        String title,
        String category,
        String author,
        String summary,
        String fileName,
        String contentType,
        String fileType,
        long sizeKb,
        int downloads,
        double rating,
        String quality,
        boolean recommended,
        LocalDateTime uploadedAt
) {
}
