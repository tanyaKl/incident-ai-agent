package com.sre.agent.core.orchestrator;

import com.sre.agent.core.agent.IncidentAgent;
import com.sre.agent.core.model.AgentContext;
import com.sre.agent.core.model.IncidentReport;
import com.sre.agent.infrastructure.config.AgentProperties;
import dev.langchain4j.model.input.PromptTemplate;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Orchestrator implementing a resilient State Machine for incident analysis.
 * <p>
 * Workflow Stages:
 * 1. EXTRACTION: Distills raw user input into technical facts.
 * 2. GENERATION: Combines facts with system knowledge to produce a structured JSON report.
 * 3. COMPLETED: Terminal state returning the validated DTO.
 * <p>
 * Resilience Features:
 * - Exponential Backoff for Rate Limits (429/QUOTA).
 * - Self-Correction loop for LLM hallucinations or schema violations.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AgentOrchestrator {

    private static final String ERR_RATE_LIMIT = "429";
    private static final String ERR_QUOTA = "RESOURCE_EXHAUSTED";
    private static final String ERR_TIMEOUT = "timeout";
    private static final String ERR_VALIDATION = "Validation failed";
    private final IncidentAgent agent;
    private final AgentProperties props;
    private final Validator validator;

    public IncidentReport analyze(String rawInput) {
        log.info("Initiating incident analysis workflow...");

        AgentContext context = AgentContext.builder()
                .input(rawInput)
                .knowledge(props.getKnowledge())
                .language(props.getTargetLanguage())
                .build();

        AnalysisStep currentStep = AnalysisStep.EXTRACTION;

        while (currentStep != AnalysisStep.COMPLETED) {
            currentStep = executeStepWithRetry(currentStep, context);
        }

        return context.getResult();
    }

    private AnalysisStep executeStepWithRetry(AnalysisStep step, AgentContext context) {
        for (int attempt = 1; attempt <= props.getMaxRetries(); attempt++) {
            try {
                return performStepLogic(step, context);
            } catch (Exception e) {
                log.warn("{} attempt {}/{} failed: {}", step, attempt, props.getMaxRetries(), e.getMessage());

                if (!isRetriable(e)) {
                    throw new RuntimeException(String.format("Unrecoverable error during %s", step), e);
                }

                context.updateError(props.getPrompts().getRecoveryPrefix(), e.getMessage());
                handleWaitTime(attempt, e.getMessage());
            }
        }
        throw new RuntimeException(String.format("Step %s failed after %d attempts", step, props.getMaxRetries()));
    }

    private AnalysisStep performStepLogic(AnalysisStep step, AgentContext context) {
        switch (step) {
            case EXTRACTION:
                String facts = agent.extract(render(props.getPrompts().getExtract(), context.asMap()));
                context.setFacts(facts);
                return AnalysisStep.GENERATION;

            case GENERATION:
                IncidentReport report = agent.generate(
                        render(props.getPrompts().getSystem(), context.asMap()),
                        render(props.getPrompts().getGenerate(), context.asMap())
                );
                validateReport(report);
                context.setResult(report);
                return AnalysisStep.COMPLETED;

            default:
                throw new IllegalStateException(String.format("Unknown workflow step: %s", step));
        }
    }

    private String render(String template, Map<String, Object> variables) {
        return PromptTemplate.from(template).apply(variables).text();
    }

    private void validateReport(IncidentReport report) {
        Set<ConstraintViolation<IncidentReport>> violations = validator.validate(report);
        if (!violations.isEmpty()) {
            String details = violations.stream()
                    .map(v -> String.format("%s: %s", v.getPropertyPath(), v.getMessage()))
                    .collect(Collectors.joining("; "));
            throw new RuntimeException(String.format("%s: %s", ERR_VALIDATION, details));
        }
    }

    private boolean isRetriable(Exception e) {
        String msg = e.getMessage();
        return containsAny(msg, ERR_RATE_LIMIT, ERR_QUOTA, ERR_TIMEOUT, ERR_VALIDATION);
    }

    private void handleWaitTime(int attempt, String errorMsg) {
        try {
            Thread.sleep(calculateBackoffMillis(attempt, errorMsg));
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Analysis interrupted", ie);
        }
    }

    private long calculateBackoffMillis(int attempt, String errorMsg) {
        if (containsAny(errorMsg, ERR_RATE_LIMIT, ERR_QUOTA)) {
            return (long) Math.pow(2, attempt) * 1000;
        }
        return 500L;
    }

    private boolean containsAny(String source, String... keywords) {
        if (source == null) return false;
        for (String key : keywords) {
            if (source.contains(key)) return true;
        }
        return false;
    }
}
