package com.agent.ollama.tools;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

@Component
public class DiagnosticTools {

    private String normalizeService(String serviceName) {
        if (serviceName == null) return "";
        return serviceName.toLowerCase().replaceAll("[^a-z0-9]", "");
    }

    @Tool(description = "Search application error logs for a given service name and time window (HH:mm format).")
    public String searchLogs(@ToolParam(description = "Microservice name, e.g., payment-service") String serviceName,
                             @ToolParam(description = "Time window in HH:mm format, e.g., 14:00-14:15") String timeWindow){

        if(!timeWindow.matches("\\d{2}:\\d{2}-\\d{2}:\\{2}")){
            return "Error: Invalid time window, Expected HH:mm-HH:mm (e.g., 14:00-14:15).";
        }

        if ("paymentservice".equals(normalizeService(serviceName))) {
            return """
                [14:04:58] WARN  HikariPool-1 - Connection is not available, request timed out after 30000ms.
                [14:05:02] ERROR PaymentController - Downstream gateway timeout (504) for txn_id=99481
                """;
        }
        return "No logs found for service: " + serviceName;
    }

    @Tool(description = "Query latency and connection pool metrics for a service.")
    public String queryMetric(@ToolParam(description = "Microservice Name") String serviceName){

        if("payment-service".equalsIgnoreCase(serviceName)){
            return "active_db_connections=50/50 (100% utilized), p99_latency=30120ms since 14:04 UTC";
        }

        return "Metrics nominal for " + serviceName;
    }

}
