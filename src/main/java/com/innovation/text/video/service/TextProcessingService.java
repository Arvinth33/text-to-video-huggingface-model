package com.innovation.text.video.service;

import com.innovation.text.video.dto.TextRequest;
import com.innovation.text.video.dto.TextResponse;
import com.innovation.text.video.dto.VideoGenerationRequest;
import com.innovation.text.video.dto.VideoGenerationResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Service
public class TextProcessingService {

    private static final Logger logger = LoggerFactory.getLogger(TextProcessingService.class);

    private final HuggingFaceService huggingFaceService;
    private final FalAiService falAiService;

    public TextProcessingService(HuggingFaceService huggingFaceService, FalAiService falAiService) {
        this.huggingFaceService = huggingFaceService;
        this.falAiService = falAiService;
    }

    public Mono<TextResponse> processText(TextRequest textRequest) {
        return Mono.just(new TextResponse(
                "Text received successfully",
                textRequest.text(),
                textRequest.text().length()
        ));
    }

    public Mono<VideoGenerationResponse> processTextToVideo(TextRequest textRequest) {
        VideoGenerationRequest videoRequest = new VideoGenerationRequest(
                textRequest.text(),
                16,  // num_frames - can be configurable
                8    // fps - can be configurable
        );

        if (falAiService.isFalAiConfigured()) {
            logger.info("Using fal.ai service (provider='fal-ai') for video generation");
            return falAiService.generateVideoViaFalAi(videoRequest);
        } else {
            logger.info("Using standard Hugging Face Inference API for video generation");
            return huggingFaceService.generateVideo(videoRequest);
        }
    }
}

