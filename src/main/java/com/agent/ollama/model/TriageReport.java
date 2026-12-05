package com.agent.ollama.model;

import java.util.List;

public record TriageReport(
        String rootCause,
        String severity,
        List<String> evidence,
        String proposedFix
) {
}
