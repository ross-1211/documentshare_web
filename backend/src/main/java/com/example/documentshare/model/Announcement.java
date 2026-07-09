package com.example.documentshare.model;

import java.time.LocalDate;

public record Announcement(
        long id,
        String title,
        String content,
        LocalDate publishedAt,
        boolean pinned
) {
}
