package com.innovation.text.video.dto;

public record VideoGenerationRequest(
        String prompt,
        Integer numFrames,
        Integer fps
) {
    // Default constructor with sensible defaults
    public VideoGenerationRequest(String prompt) {
        this(prompt, 16, 8);
    }
}

