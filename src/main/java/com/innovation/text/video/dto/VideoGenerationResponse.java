package com.innovation.text.video.dto;

public record VideoGenerationResponse(
        String message,
        String videoUrl,
        String status,
        String prompt,
        Long processingTimeMs
) {
}

