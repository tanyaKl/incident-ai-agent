package com.sre.agent.core.orchestrator;

import com.sre.agent.core.agent.IncidentAgent;
import com.sre.agent.core.model.IncidentReport;
import com.sre.agent.infrastructure.config.AgentProperties;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Technical test suite for AgentOrchestrator state machine logic.
 */
@ExtendWith(MockitoExtension.class)
class AgentOrchestratorTest {

    @Mock
    private IncidentAgent agent;

    @Mock
    private AgentProperties props;

    @Mock
    private Validator validator;

    @InjectMocks
    private AgentOrchestrator orchestrator;

    @BeforeEach
    void setUp() {
        AgentProperties.Prompts mockPrompts = new AgentProperties.Prompts();
        mockPrompts.setSystem("System: {{language}}");
        mockPrompts.setExtract("Extract: {{input}}");
        mockPrompts.setGenerate("Generate facts: {{facts}} context: {{knowledge}} error: {{error_feedback}}");
        mockPrompts.setRecoveryPrefix("Fix error:");

        lenient().when(props.getMaxRetries()).thenReturn(3);
        lenient().when(props.getTargetLanguage()).thenReturn("English");
        lenient().when(props.getKnowledge()).thenReturn("System Knowledge");
        lenient().when(props.getPrompts()).thenReturn(mockPrompts);
    }

    @Test
    @DisplayName("Successfully analyze incident on the first attempt")
    void analyze_SuccessFirstAttempt() {
        when(agent.extract(anyString())).thenReturn("Extracted Facts");
        when(agent.generate(anyString(), anyString())).thenReturn(createMockReport());
        when(validator.validate(any())).thenReturn(Collections.emptySet());

        IncidentReport result = orchestrator.analyze("Service is down");

        assertNotNull(result);
        assertEquals("Database", result.getCategory());
        verify(agent, times(1)).extract(anyString());
        verify(agent, times(1)).generate(anyString(), anyString());
    }

    @Test
    @DisplayName("Successfully recover after an LLM validation failure")
    void analyze_RecoveryAfterFailure() {
        when(agent.extract(anyString())).thenReturn("Facts");

        when(agent.generate(anyString(), anyString()))
                .thenThrow(new RuntimeException("Validation failed: missing summary"))
                .thenReturn(createMockReport());

        when(validator.validate(any())).thenReturn(Collections.emptySet());

        IncidentReport result = orchestrator.analyze("Fix on second attempt");

        assertNotNull(result);
        verify(agent, times(1)).extract(anyString());
        verify(agent, times(2)).generate(anyString(), anyString());
    }

    @Test
    @DisplayName("Fail execution when extraction stage consistently times out")
    void analyze_ExtractionPersistentFailure() {
        when(agent.extract(anyString())).thenThrow(new RuntimeException("timeout"));

        assertThrows(RuntimeException.class, () -> orchestrator.analyze("Connection issue"));

        verify(agent, times(3)).extract(anyString());
        verify(agent, never()).generate(anyString(), anyString());
    }

    private IncidentReport createMockReport() {
        return new IncidentReport(
                "Database",
                "High CPU detected",
                "high",
                List.of(new IncidentReport.Hypothesis("H1", "Reason", List.of("Step 1")))
        );
    }
}
