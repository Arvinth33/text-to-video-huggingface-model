package com.innovation.text.video.controller;

import com.innovation.text.video.dto.ImageGenerationResponse;
import com.innovation.text.video.dto.TextRequest;
import com.innovation.text.video.dto.TextResponse;
import com.innovation.text.video.dto.VideoGenerationResponse;
import com.innovation.text.video.service.HuggingFaceService;
import com.innovation.text.video.service.TextProcessingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.time.Duration;

@RestController
@Validated
@CrossOrigin(origins = "*", maxAge = 3600)
public class TextController {

    private final TextProcessingService textProcessingService;
    private final HuggingFaceService huggingFaceService;

    public TextController(TextProcessingService textProcessingService,
                         HuggingFaceService huggingFaceService) {
        this.textProcessingService = textProcessingService;
        this.huggingFaceService = huggingFaceService;
    }

    // Version 1 and 2 endpoints
    @PostMapping({"/api/v1/text/process", "/api/v2/text/process"})
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Mono<TextResponse> processText(@Valid @RequestBody TextRequest textRequest) {
        return textProcessingService.processText(textRequest)
                .timeout(Duration.ofSeconds(30))
                .retryWhen(Retry.backoff(3, Duration.ofMillis(100))
                        .maxBackoff(Duration.ofSeconds(2))
                        .filter(throwable -> !(throwable instanceof IllegalArgumentException)));
    }

    // NEW: Generate video from text
    @PostMapping({"/api/v1/text/generate-video", "/api/v2/text/generate-video"})
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Mono<VideoGenerationResponse> generateVideo(@Valid @RequestBody TextRequest textRequest) {
        return textProcessingService.processTextToVideo(textRequest)
                .timeout(Duration.ofSeconds(180))  // 3 minutes timeout for video generation
                .retryWhen(Retry.backoff(2, Duration.ofSeconds(5))
                        .maxBackoff(Duration.ofSeconds(30))
                        .filter(throwable -> throwable.getMessage() != null &&
                                throwable.getMessage().contains("Model is loading")));
    }

    @PostMapping({"/api/v1/text/generate-image", "/api/v2/text/generate-image"})
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Mono<ImageGenerationResponse> generateImage(@Valid @RequestBody TextRequest textRequest) {
        return huggingFaceService.generateImage(textRequest.text())
                .timeout(Duration.ofSeconds(60))  // 1 minute timeout for image generation
                .retryWhen(Retry.backoff(2, Duration.ofSeconds(5))
                        .maxBackoff(Duration.ofSeconds(30))
                        .filter(throwable -> throwable.getMessage() != null &&
                                throwable.getMessage().contains("Model is loading")));
    }

    @GetMapping({"/api/v1/text/health", "/api/v2/text/health"})
    public Mono<String> health() {
        return Mono.just("Text API is running!");
    }

    // Version 2 only endpoint
    @GetMapping("/api/v2/text/features")
    public Mono<String> features() {
        return Mono.just("API v2 features: Enhanced validation, better retry logic, metrics, video generation");
    }

    @GetMapping({"/api/v1/text/model-status", "/api/v2/text/model-status"})
    public Mono<String> checkModelStatus() {
        return huggingFaceService.checkModelStatus();
    }

    @GetMapping({"/api/v1/text/image-model-status", "/api/v2/text/image-model-status"})
    public Mono<String> checkImageModelStatus() {
        return huggingFaceService.checkImageModelStatus();
    }
}

