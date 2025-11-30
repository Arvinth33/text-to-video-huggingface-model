package com.innovation.text.video.dto;

public record ImageGenerationResponse(
        String message,
        String imageUrl,
        String status,
        String prompt,
        Long processingTimeMs
) {
}

