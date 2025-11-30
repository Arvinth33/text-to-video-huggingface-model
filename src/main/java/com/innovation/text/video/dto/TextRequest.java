package com.innovation.text.video.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TextRequest(
        @NotBlank(message = "Text cannot be blank")
        @Size(min = 1, max = 10000, message = "Text must be between 1 and 10000 characters")
        String text
) {
}

