package com.example.documentshare.model;

public record StatsOverview(
        int userCount,
        int documentCount,
        int categoryCount,
        int totalDownloads,
        double averageRating
) {
}
