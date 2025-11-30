package com.innovation.text.video.service;

import com.innovation.text.video.dto.VideoGenerationRequest;
import com.innovation.text.video.dto.VideoGenerationResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

/**
 * Service for integrating with fal.ai API for text-to-video generation
 * This replicates the Python code:
 * client = InferenceClient(provider="fal-ai", api_key=os.environ["HF_TOKEN"])
 * video = client.text_to_video("prompt", model="Wan-AI/Wan2.2-T2V-A14B-Diffusers")
 */
@Service
public class FalAiService {

    private static final Logger logger = LoggerFactory.getLogger(FalAiService.class);

    @Value("${fal.ai.api.url:https://fal.run/fal-ai}")
    private String falAiApiUrl;

    @Value("${fal.ai.api.key:}")
    private String falAiApiKey;

    @Value("${fal.ai.text-to-video.model:fal-ai/wan2-text-to-video}")
    private String falAiModel;

    @Value("${video.output.directory:./videos}")
    private String videoOutputDirectory;

    private WebClient falAiWebClient;

    /**
     * Generate video using fal.ai API
     */
    public Mono<VideoGenerationResponse> generateVideoViaFalAi(VideoGenerationRequest request) {
        long startTime = System.currentTimeMillis();

        logger.info("Starting fal.ai video generation for prompt: {}", request.prompt());

        // Use Hugging Face token if fal.ai key not set
        String apiKey = falAiApiKey.isEmpty() ? System.getenv("HF_TOKEN") : falAiApiKey;

        if (apiKey == null || apiKey.isEmpty()) {
            logger.error("No API key found. Set FAL_AI_KEY or HF_TOKEN environment variable");
            return Mono.just(new VideoGenerationResponse(
                    "Error: No API key found. Set FAL_AI_KEY or HF_TOKEN",
                    null,
                    "FAILED",
                    request.prompt(),
                    System.currentTimeMillis() - startTime
            ));
        }

        return callFalAiAPI(request, apiKey)
                .flatMap(videoData -> saveVideoToFile(videoData, request.prompt()))
                .map(videoPath -> {
                    long processingTime = System.currentTimeMillis() - startTime;
                    logger.info("fal.ai video generation completed in {}ms", processingTime);

                    return new VideoGenerationResponse(
                            "Video generated successfully via fal.ai",
                            videoPath,
                            "COMPLETED",
                            request.prompt(),
                            processingTime
                    );
                })
                .onErrorResume(error -> {
                    logger.error("Error generating video via fal.ai: {}", error.getMessage(), error);
                    long processingTime = System.currentTimeMillis() - startTime;

                    return Mono.just(new VideoGenerationResponse(
                            "Video generation failed: " + error.getMessage(),
                            null,
                            "FAILED",
                            request.prompt(),
                            processingTime
                    ));
                });
    }

    /**
     * Call fal.ai API for text-to-video
     * Equivalent to: client.text_to_video(prompt, model="Wan-AI/Wan2.2-T2V-A14B-Diffusers")
     */
    private Mono<byte[]> callFalAiAPI(VideoGenerationRequest request, String apiKey) {
        // Initialize WebClient if not already done
        if (falAiWebClient == null) {
            falAiWebClient = WebClient.builder()
                    .baseUrl(falAiApiUrl)
                    .defaultHeader(HttpHeaders.AUTHORIZATION, "Key " + apiKey)
                    .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .build();
        }

        // Construct request payload matching fal.ai API format
        Map<String, Object> payload = Map.of(
                "prompt", request.prompt(),
                "model", "Wan-AI/Wan2.2-T2V-A14B-Diffusers",
                "num_frames", request.numFrames() != null ? request.numFrames() : 16,
                "fps", request.fps() != null ? request.fps() : 8
        );

        logger.info("Calling fal.ai API: {} with model: Wan-AI/Wan2.2-T2V-A14B-Diffusers", falAiModel);

        return falAiWebClient
                .post()
                .uri("/" + falAiModel)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(payload)
                .retrieve()
                .onStatus(status -> status == HttpStatus.SERVICE_UNAVAILABLE, response -> {
                    logger.warn("fal.ai model is loading");
                    return Mono.error(new RuntimeException("Model is loading. Please try again."));
                })
                .onStatus(status -> status.isError(), response ->
                        response.bodyToMono(String.class)
                                .map(errorBody -> {
                                    logger.error("fal.ai API error: {}", errorBody);
                                    return new RuntimeException("fal.ai API error: " + errorBody);
                                })
                                .defaultIfEmpty(new RuntimeException("Unknown error from fal.ai API"))
                                .flatMap(Mono::error)
                )
                .bodyToFlux(DataBuffer.class)
                .reduce(DataBuffer::write)
                .map(dataBuffer -> {
                    byte[] bytes = new byte[dataBuffer.readableByteCount()];
                    dataBuffer.read(bytes);
                    DataBufferUtils.release(dataBuffer);
                    return bytes;
                })
                .doOnSuccess(bytes -> logger.info("Received video data from fal.ai: {} bytes", bytes.length));
    }

    /**
     * Save video data to file
     */
    private Mono<String> saveVideoToFile(byte[] videoData, String prompt) {
        return Mono.fromCallable(() -> {
            Path outputDir = Paths.get(videoOutputDirectory);
            if (!Files.exists(outputDir)) {
                Files.createDirectories(outputDir);
            }

            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            String sanitizedPrompt = prompt.replaceAll("[^a-zA-Z0-9]", "_").substring(0, Math.min(30, prompt.length()));
            String filename = String.format("video_falai_%s_%s.mp4", timestamp, sanitizedPrompt);
            Path videoPath = outputDir.resolve(filename);

            Files.write(videoPath, videoData, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);

            logger.info("Video saved to: {}", videoPath.toAbsolutePath());

            return videoPath.toAbsolutePath().toString();
        });
    }

    /**
     * Check if fal.ai is configured properly
     */
    public boolean isFalAiConfigured() {
        String apiKey = falAiApiKey.isEmpty() ? System.getenv("HF_TOKEN") : falAiApiKey;
        return apiKey != null && !apiKey.isEmpty();
    }
}

