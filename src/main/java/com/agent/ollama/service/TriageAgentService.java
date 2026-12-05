package com.agent.ollama.service;

import com.agent.ollama.model.TriageReport;
import com.agent.ollama.tools.DiagnosticTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.DefaultToolCallingManager;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.model.tool.ToolExecutionResult;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class TriageAgentService {

    private final ChatModel chatModel;
    private final ChatClient structureClient;
    private final ToolCallingManager toolCallingManager;
    private final ToolCallback[] diagnosticCallBacks;

    public TriageAgentService(ChatModel chatModel, DiagnosticTools diagnosticTools) {
        this.chatModel = chatModel;
        this.structureClient = ChatClient.builder(chatModel).build();
        this.toolCallingManager = DefaultToolCallingManager.builder().build();
        this.diagnosticCallBacks = ToolCallbacks.from(diagnosticTools);
    }

    public TriageReport investigate(String alertMessage){
        List<Message> history = new ArrayList<>();
        history.add(new UserMessage("""
            You are an SRE Incident Triage Agent.
            RULES:
            1. Always call queryMetrics and searchLogs BEFORE forming any conclusion.
            2. Do not invent timestamps, metrics, or error codes.
            3. Once you have gathered sufficient tool evidence, provide a concise plain-text summary.
            """));
        history.add(new UserMessage(alertMessage));

        OllamaChatOptions options = OllamaChatOptions.builder()
                .model("qwen2.5:3b")
                .temperature(0.1)
                .numCtx(2048)
                .toolCallbacks(diagnosticCallBacks)
                .build();

        String rawInvestigationSummary = null;
        int maxIteration = 5;

        for(int step = 0; step < maxIteration; step++){//why we are doing this multiple times

            Prompt prompt = new Prompt(history, options);
            ChatResponse response = chatModel.call(prompt); //how chat model is calling the LLM

            AssistantMessage assistantMessage = response.getResult().getOutput();
            history.add(assistantMessage);

            if(response.hasToolCalls()){//what exactly happens here
                //what is happening here toolCallingManager.executeToolCalls
               ToolExecutionResult executionResult = toolCallingManager
                       .executeToolCalls(prompt, response);
               history = new ArrayList<>(executionResult.conversationHistory());
            }else{
                rawInvestigationSummary = assistantMessage.getText();
                break;
            }
        }

        if (rawInvestigationSummary == null) {
            throw new IllegalStateException("Llama exceeded max_iterations (" + maxIteration + ")");
        }

        return verifyAndFormat(rawInvestigationSummary, history);
    }

    private TriageReport verifyAndFormat(String draftSummary, List<Message> evidenceHistory){
        return structureClient.prompt()
                .system("""
                    Verify the draft summary against the tool outputs in the conversation.
                    Remove any claim not directly backed by tool output.
                    Return ONLY valid JSON matching the requested schema.
                    """)
                .messages(evidenceHistory)
                .user("Verify and format this report:\n" + draftSummary)
                .call()
                .entity(TriageReport.class);
    }


}
