package com.sre.agent.core.agent;

import com.sre.agent.core.model.IncidentReport;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;

public interface IncidentAgent {

    @UserMessage("{{query}}")
    String extract(@V("query") String query);

    @SystemMessage("{{systemPrompt}}")
    @UserMessage("{{userPrompt}}")
    IncidentReport generate(
            @V("systemPrompt") String systemPrompt,
            @V("userPrompt") String userPrompt
    );
}
