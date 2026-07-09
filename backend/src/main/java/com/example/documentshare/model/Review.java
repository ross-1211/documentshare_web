package com.example.documentshare.model;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record Review(
        long documentId,
        @Min(1) @Max(5) int rating,
        @NotBlank String comment
) {
}
