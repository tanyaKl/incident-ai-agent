package com.sre.agent.core.model;

import lombok.Builder;
import lombok.Data;

import java.util.HashMap;
import java.util.Map;

/**
 * State context for the Incident AI Agent.
 * Encapsulates all data required for the multi-stage analysis workflow.
 */
@Data
@Builder
public class AgentContext {

    public static final String KEY_INPUT = "input";
    public static final String KEY_FACTS = "facts";
    public static final String KEY_KNOWLEDGE = "knowledge";
    public static final String KEY_ERROR = "error_feedback";
    public static final String KEY_LANGUAGE = "language";

    /**
     * Raw incident description provided by the user
     */
    private final String input;

    /**
     * System architecture and historical incident data from configuration
     */
    private final String knowledge;

    /**
     * Target language for the AI response (e.g., English, Russian)
     */
    private final String language;

    /**
     * Technical facts extracted by the LLM during the first phase
     */
    private String facts;

    /**
     * Feedback provided to the LLM if a previous generation attempt failed
     */
    private String errorFeedback;

    /**
     * Final structured report produced by the LLM
     */
    private IncidentReport result;

    /**
     * Converts context fields into a Map for the LangChain4j PromptTemplate.
     *
     * @return map of placeholders and their current values.
     */
    public Map<String, Object> asMap() {
        Map<String, Object> map = new HashMap<>();
        map.put(KEY_INPUT, input);
        map.put(KEY_FACTS, facts != null ? facts : "");
        map.put(KEY_KNOWLEDGE, knowledge);
        map.put(KEY_LANGUAGE, language);
        map.put(KEY_ERROR, errorFeedback != null ? errorFeedback : "");
        return map;
    }

    public void updateError(String prefix, String errorMessage) {
        this.errorFeedback = String.format("%s %s", prefix, errorMessage);
    }
}
