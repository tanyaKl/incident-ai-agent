package com.sre.agent.infrastructure.config;

import com.sre.agent.core.agent.IncidentAgent;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.googleai.GoogleAiGeminiChatModel;
import dev.langchain4j.service.AiServices;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
@EnableConfigurationProperties(AgentProperties.class)
@Slf4j
public class AiConfig {

    @Bean
    public IncidentAgent incidentAgent(
            @Value("${ai.gemini-key}") String apiKey,
            @Value("${ai.gemini.model-name}") String modelName,
            @Value("${ai.gemini.temperature}") Double temperature) {

        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("Gemini API key is missing. Ensure GEMINI_API_KEY is set in environment.");
        }

        log.info("AI Agent initialized successfully with model: {}", modelName);

        ChatLanguageModel model = GoogleAiGeminiChatModel.builder()
                .apiKey(apiKey)
                .modelName(modelName)
                .timeout(Duration.ofSeconds(120))
                .temperature(temperature)
                .logRequestsAndResponses(true)  
                .build();

        return AiServices.builder(IncidentAgent.class)
                .chatLanguageModel(model)
                .build();
    }
}
