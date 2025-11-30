package com.innovation.text.video.service;

import com.innovation.text.video.dto.ImageGenerationResponse;
import com.innovation.text.video.dto.VideoGenerationRequest;
import com.innovation.text.video.dto.VideoGenerationResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

@Service
public class HuggingFaceService {

    private static final Logger logger = LoggerFactory.getLogger(HuggingFaceService.class);

    private final WebClient huggingFaceWebClient;

    @Value("${huggingface.text-to-video.model}")
    private String textToVideoModel;

    @Value("${huggingface.text-to-image.model:stabilityai/stable-diffusion-2-1}")
    private String textToImageModel;

    @Value("${video.output.directory:./videos}")
    private String videoOutputDirectory;

    @Value("${image.output.directory:./images}")
    private String imageOutputDirectory;

    public HuggingFaceService(@Qualifier("huggingFaceWebClient") WebClient huggingFaceWebClient) {
        this.huggingFaceWebClient = huggingFaceWebClient;
    }

    /**
     * Generate video from text using Hugging Face model
     */
    public Mono<VideoGenerationResponse> generateVideo(VideoGenerationRequest request) {
        long startTime = System.currentTimeMillis();

        logger.info("Starting video generation for prompt: {}", request.prompt());

        return callHuggingFaceAPI(request)
                .flatMap(videoData -> saveVideoToFile(videoData, request.prompt()))
                .map(videoPath -> {
                    long processingTime = System.currentTimeMillis() - startTime;
                    logger.info("Video generation completed in {}ms", processingTime);

                    return new VideoGenerationResponse(
                            "Video generated successfully",
                            videoPath,
                            "COMPLETED",
                            request.prompt(),
                            processingTime
                    );
                })
                .onErrorResume(error -> {
                    logger.error("Error generating video: {}", error.getMessage(), error);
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
     * Call Hugging Face Inference API
     */
    private Mono<byte[]> callHuggingFaceAPI(VideoGenerationRequest request) {
        String modelEndpoint = "/" + textToVideoModel;

        Map<String, Object> payload = Map.of(
                "inputs", request.prompt(),
                "parameters", Map.of(
                        "num_frames", request.numFrames() != null ? request.numFrames() : 16,
                        "fps", request.fps() != null ? request.fps() : 8
                )
        );

        logger.info("Calling Hugging Face API: {} with prompt: {}", modelEndpoint, request.prompt());

        return huggingFaceWebClient
                .post()
                .uri(modelEndpoint)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(payload)
                .retrieve()
                .onStatus(status -> status == HttpStatus.SERVICE_UNAVAILABLE, response -> {
                    logger.warn("Model is loading, please retry after some time");
                    return Mono.error(new RuntimeException("Model is loading. Please try again in a few moments."));
                })
                .onStatus(status -> status.isError(), response ->
                    response.bodyToMono(String.class)
                            .map(errorBody -> {
                                logger.error("Hugging Face API error: {}", errorBody);
                                return new RuntimeException("Hugging Face API error: " + errorBody);
                            })
                            .defaultIfEmpty(new RuntimeException("Unknown error from Hugging Face API"))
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
                .doOnSuccess(bytes -> logger.info("Received video data: {} bytes", bytes.length));
    }

    /**
     * Save video data to file
     */
    private Mono<String> saveVideoToFile(byte[] videoData, String prompt) {
        return Mono.fromCallable(() -> {
            // Create output directory if it doesn't exist
            Path outputDir = Paths.get(videoOutputDirectory);
            if (!Files.exists(outputDir)) {
                Files.createDirectories(outputDir);
            }

            // Generate unique filename
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            String sanitizedPrompt = prompt.replaceAll("[^a-zA-Z0-9]", "_").substring(0, Math.min(30, prompt.length()));
            String filename = String.format("video_%s_%s.mp4", timestamp, sanitizedPrompt);
            Path videoPath = outputDir.resolve(filename);

            // Write video data to file
            Files.write(videoPath, videoData, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);

            logger.info("Video saved to: {}", videoPath.toAbsolutePath());

            return videoPath.toAbsolutePath().toString();
        });
    }

    /**
     * Generate image from text using Stable Diffusion (Working alternative to video generation)
     */
    public Mono<ImageGenerationResponse> generateImage(String prompt) {
        long startTime = System.currentTimeMillis();

        logger.info("Starting image generation for prompt: {}", prompt);

        return callStableDiffusionAPI(prompt)
                .flatMap(imageData -> saveImageToFile(imageData, prompt))
                .map(imagePath -> {
                    long processingTime = System.currentTimeMillis() - startTime;
                    logger.info("Image generation completed in {}ms", processingTime);

                    return new ImageGenerationResponse(
                            "Image generated successfully",
                            imagePath,
                            "COMPLETED",
                            prompt,
                            processingTime
                    );
                })
                .onErrorResume(error -> {
                    logger.error("Error generating image: {}", error.getMessage(), error);
                    long processingTime = System.currentTimeMillis() - startTime;

                    return Mono.just(new ImageGenerationResponse(
                            "Image generation failed: " + error.getMessage(),
                            null,
                            "FAILED",
                            prompt,
                            processingTime
                    ));
                });
    }

    /**
     * Call Stable Diffusion API for text-to-image
     */
    private Mono<byte[]> callStableDiffusionAPI(String prompt) {
        String modelEndpoint = "/" + textToImageModel;

        Map<String, Object> payload = Map.of("inputs", prompt);

        logger.info("Calling Stable Diffusion API: {} with prompt: {}", modelEndpoint, prompt);

        return huggingFaceWebClient
                .post()
                .uri(modelEndpoint)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(payload)
                .retrieve()
                .onStatus(status -> status == HttpStatus.SERVICE_UNAVAILABLE, response -> {
                    logger.warn("Model is loading, please retry after some time");
                    return Mono.error(new RuntimeException("Model is loading. Please try again in a few moments."));
                })
                .onStatus(status -> status.isError(), response ->
                    response.bodyToMono(String.class)
                            .map(errorBody -> {
                                logger.error("Hugging Face API error: {}", errorBody);
                                return new RuntimeException("Hugging Face API error: " + errorBody);
                            })
                            .defaultIfEmpty(new RuntimeException("Unknown error from Hugging Face API"))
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
                .doOnSuccess(bytes -> logger.info("Received image data: {} bytes", bytes.length));
    }

    /**
     * Save image data to file
     */
    private Mono<String> saveImageToFile(byte[] imageData, String prompt) {
        return Mono.fromCallable(() -> {
            // Create output directory if it doesn't exist
            Path outputDir = Paths.get(imageOutputDirectory);
            if (!Files.exists(outputDir)) {
                Files.createDirectories(outputDir);
            }

            // Generate unique filename
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            String sanitizedPrompt = prompt.replaceAll("[^a-zA-Z0-9]", "_").substring(0, Math.min(30, prompt.length()));
            String filename = String.format("image_%s_%s.png", timestamp, sanitizedPrompt);
            Path imagePath = outputDir.resolve(filename);

            // Write image data to file
            Files.write(imagePath, imageData, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);

            logger.info("Image saved to: {}", imagePath.toAbsolutePath());

            return imagePath.toAbsolutePath().toString();
        });
    }

    /**
     * Check model status
     * Note: Authorization header is automatically included via WebClient default headers
     */
    public Mono<String> checkModelStatus() {
        String modelEndpoint = "/" + textToVideoModel;

        logger.info("Checking model status for: {}", textToVideoModel);

        return huggingFaceWebClient
                .get()
                .uri(modelEndpoint)
                .retrieve()
                .bodyToMono(String.class)
                .map(response -> {
                    logger.info("Model is ready and responding");
                    return "Model '" + textToVideoModel + "' is ready";
                })
                .onErrorResume(WebClientResponseException.class, error -> {
                    HttpStatus status = (HttpStatus) error.getStatusCode();

                    if (status == HttpStatus.SERVICE_UNAVAILABLE) {
                        logger.warn("Model is loading, status: {}", status);
                        return Mono.just("Model is loading. Please wait and try again.");
                    }

                    if (status == HttpStatus.UNAUTHORIZED) {
                        logger.error("Unauthorized: Invalid or missing Hugging Face API token");
                        return Mono.just("Error: Invalid or missing API token. Please set HUGGINGFACE_TOKEN environment variable.");
                    }

                    if (status == HttpStatus.GONE) {
                        logger.error("Model not found (410 Gone): {} - Model may be deprecated or moved", textToVideoModel);
                        return Mono.just("Error: Model '" + textToVideoModel + "' is no longer available (410 Gone). " +
                                "Please update 'huggingface.text-to-video.model' in application.properties. " +
                                "Try: ali-vilab/text-to-video-ms-1.7b or cerspense/zeroscope_v2_576w");
                    }

                    if (status == HttpStatus.NOT_FOUND) {
                        logger.error("Model not found (404): {}", textToVideoModel);
                        return Mono.just("Error: Model '" + textToVideoModel + "' not found. Please check the model name.");
                    }

                    logger.error("Model status check failed: {}", error.getMessage());
                    return Mono.just("Model status unknown: " + status + " - " + error.getMessage());
                });
    }

    /**
     * Check image model status
     * Note: Authorization header is automatically included via WebClient default headers
     */
    public Mono<String> checkImageModelStatus() {
        String modelEndpoint = "/" + textToImageModel;

        logger.info("Checking image model status for: {}", textToImageModel);

        return huggingFaceWebClient
                .get()
                .uri(modelEndpoint)
                .retrieve()
                .bodyToMono(String.class)
                .map(response -> {
                    logger.info("Image model is ready and responding");
                    return "Image Model '" + textToImageModel + "' is ready ✓";
                })
                .onErrorResume(WebClientResponseException.class, error -> {
                    HttpStatus status = (HttpStatus) error.getStatusCode();

                    if (status == HttpStatus.SERVICE_UNAVAILABLE) {
                        logger.warn("Image model is loading, status: {}", status);
                        return Mono.just("Image model is loading. Please wait and try again.");
                    }

                    if (status == HttpStatus.UNAUTHORIZED) {
                        logger.error("Unauthorized: Invalid or missing Hugging Face API token");
                        return Mono.just("Error: Invalid or missing API token. Please set HUGGINGFACE_TOKEN environment variable.");
                    }

                    if (status == HttpStatus.GONE) {
                        logger.error("Image model not found (410 Gone): {}", textToImageModel);
                        return Mono.just("Error: Image Model '" + textToImageModel + "' is no longer available (410 Gone). " +
                                "Please update 'huggingface.text-to-image.model' in application.properties.");
                    }

                    if (status == HttpStatus.NOT_FOUND) {
                        logger.error("Image model not found (404): {}", textToImageModel);
                        return Mono.just("Error: Image Model '" + textToImageModel + "' not found. Please check the model name.");
                    }

                    logger.error("Image model status check failed: {}", error.getMessage());
                    return Mono.just("Image model status unknown: " + status + " - " + error.getMessage());
                });
    }
}

