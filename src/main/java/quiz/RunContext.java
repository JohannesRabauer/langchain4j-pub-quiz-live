package quiz;

import dev.langchain4j.agentic.observability.AgentInvocationError;
import dev.langchain4j.agentic.observability.AgentListener;
import dev.langchain4j.agentic.observability.AgentRequest;
import dev.langchain4j.agentic.observability.AgentResponse;
import dev.langchain4j.model.chat.ChatModel;

import java.util.Map;
import java.util.stream.Collectors;

/** What a step gets: the model, and a listener that feeds the timeline on the page. */
public final class RunContext {

    private final ChatModel model;
    private final RunState state;

    RunContext(ChatModel model, RunState state) {
        this.model = model;
        this.state = state;
    }

    public ChatModel model() {
        return model;
    }

    /** A line in the timeline that is not an agent call, for example a decision of a Planner. */
    public void note(String text) {
        state.note(text);
    }

    /** Register this on the root agent. Registered there, it also sees every subagent. */
    public AgentListener listener() {
        return new AgentListener() {
            @Override
            public boolean inheritedBySubagents() {
                return true;
            }

            @Override
            public void beforeAgentInvocation(AgentRequest request) {
                if (request.agent().leaf()) {
                    state.callStarted(request.agentId(), request.agentName(), summarize(request.inputs()));
                }
            }

            @Override
            public void afterAgentInvocation(AgentResponse response) {
                if (response.agent().leaf()) {
                    state.callFinished(response.agentId(), Pretty.of(response.output()));
                }
            }

            @Override
            public void onAgentInvocationError(AgentInvocationError error) {
                if (error.agent().leaf()) {
                    state.callFailed(error.agentId(), String.valueOf(error.error()));
                }
            }
        };
    }

    private static String summarize(Map<String, Object> inputs) {
        return inputs.entrySet().stream()
                .map(entry -> entry.getKey() + ": " + Pretty.of(entry.getValue()))
                .collect(Collectors.joining("\n"));
    }
}
