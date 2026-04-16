package com.sre.agent.infrastructure.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Data
@Validated
@ConfigurationProperties(prefix = "ai.agent")
public class AgentProperties {

    @Min(1)
    private int maxRetries;

    @NotBlank
    private String targetLanguage;

    @NotBlank
    private String knowledge;

    @NotNull
    private Prompts prompts = new Prompts();

    @Data
    public static class Prompts {
        @NotBlank
        private String system;
        @NotBlank
        private String extract;
        @NotBlank
        private String generate;
        @NotBlank
        private String recoveryPrefix;
    }
}
