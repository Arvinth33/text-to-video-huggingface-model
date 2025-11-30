package com.innovation.text.video.dto;

public record TextResponse(
        String message,
        String receivedText,
        int textLength
) {
}

