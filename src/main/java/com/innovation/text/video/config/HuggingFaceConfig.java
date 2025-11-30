package com.innovation.text.video.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

import java.time.Duration;

@Configuration
public class HuggingFaceConfig {

    @Value("${huggingface.api.url}")
    private String huggingFaceApiUrl;

    @Value("${huggingface.api.token}")
    private String huggingFaceToken;

    @Value("${huggingface.api.timeout:120000}")
    private int timeout;

    @Bean
    public WebClient huggingFaceWebClient() {
        HttpClient httpClient = HttpClient.create()
                .responseTimeout(Duration.ofMillis(timeout));

        return WebClient.builder()
                .baseUrl(huggingFaceApiUrl)
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                // Authorization header is set as default - included in ALL requests automatically
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + huggingFaceToken)
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .build();
    }
}

