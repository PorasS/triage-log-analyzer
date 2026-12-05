package com.agent.ollama.controller;

import com.agent.ollama.model.TriageReport;
import com.agent.ollama.service.TriageAgentService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/triage")
public class TriageController {

    private final TriageAgentService agentService;

    public TriageController(TriageAgentService agentService) {
        this.agentService = agentService;
    }

    public record AlertRequest(String alert) {}

    @PostMapping
    public TriageReport handleAlert(@RequestBody AlertRequest request) {
        return agentService.investigate(request.alert());
    }
}