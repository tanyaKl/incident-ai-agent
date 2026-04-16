package com.sre.agent.core.orchestrator;

/**
 * Defines the logical stages of the AI Agent's state machine.
 */
public enum AnalysisStep {
    /**
     * Stage 1: Distill technical facts from noisy user input
     */
    EXTRACTION,

    /**
     * Stage 2: Generate structured JSON based on facts and system knowledge
     */
    GENERATION,

    /**
     * Terminal stage: Workflow completed successfully
     */
    COMPLETED
}
