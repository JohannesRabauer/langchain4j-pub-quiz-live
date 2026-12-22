package quiz;

import dev.langchain4j.agentic.observability.AgentMonitor;
import dev.langchain4j.model.chat.ChatModel;

import java.util.ArrayList;
import java.util.List;

/** What a step gets for one run: the model, a fresh AgentMonitor for the report, and a place for notes. */
public final class RunContext {

    private final ChatModel model;
    private final AgentMonitor monitor = new AgentMonitor();
    private final List<String> notes = new ArrayList<>();

    RunContext(ChatModel model) {
        this.model = model;
    }

    public ChatModel model() {
        return model;
    }

    /** Register this as the listener of the root agent. It sees every subagent too. */
    public AgentMonitor monitor() {
        return monitor;
    }

    /** A line for the result page, for example a decision of a planner. */
    public synchronized void note(String text) {
        notes.add(text);
    }

    synchronized List<String> notes() {
        return List.copyOf(notes);
    }
}
