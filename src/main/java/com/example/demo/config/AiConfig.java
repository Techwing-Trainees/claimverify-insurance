package com.example.demo.config;

import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.googleai.GoogleAiGeminiChatModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AiConfig {

    @Value("${langchain4j.google-ai-gemini.api-key:}")
    private String apiKey;

    @Value("${langchain4j.google-ai-gemini.model-name:gemini-1.5-flash}")
    private String modelName;

    @Value("${langchain4j.google-ai-gemini.temperature:0.2}")
    private Double temperature;

    @Bean
    public ChatLanguageModel chatLanguageModel() {
        if (apiKey == null || apiKey.trim().isEmpty() || apiKey.startsWith("${")) {
            return null;
        }
        return GoogleAiGeminiChatModel.builder()
                .apiKey(apiKey)
                .modelName(modelName)
                .temperature(temperature)
                .build();
    }
}
