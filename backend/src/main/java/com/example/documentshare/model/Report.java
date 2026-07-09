package com.example.documentshare.model;

import jakarta.validation.constraints.NotBlank;

public record Report(
        long documentId,
        @NotBlank String reason
) {
}
