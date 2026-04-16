package com.sre.agent.api;

import com.sre.agent.core.model.IncidentReport;
import com.sre.agent.core.orchestrator.AgentOrchestrator;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("${app.api.base-path}${app.api.version}${app.api.endpoints.incidents}")
@Tag(name = "SRE Agent API")
@RequiredArgsConstructor
public class IncidentController {

    private final AgentOrchestrator orchestrator;

    @PostMapping(value = "/analyze", consumes = "text/plain", produces = "application/json")
    @Operation(summary = "Full incident diagnostics via AI Agent")
    public IncidentReport analyze(@RequestBody String description) {
        return orchestrator.analyze(description);
    }
}
