package quiz;

import dev.langchain4j.agentic.observability.HtmlReportGenerator;
import dev.langchain4j.agentic.scope.AgenticScope;
import dev.langchain4j.agentic.scope.AgentInvocation;
import dev.langchain4j.model.chat.ChatModel;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The parts every step shares: a context per run, the timing, and the AgentMonitor's report at the end. */
public abstract class AbstractQuizStep implements QuizStep {

    /** What a step hands back. The score is null when the step has no fact check. */
    protected record Outcome(String theme, Quiz quiz, Double score) {
    }

    private final ChatModel model;

    protected AbstractQuizStep(ChatModel model) {
        this.model = model;
    }

    protected abstract Outcome execute(Map<String, String> params, RunContext ctx);

    @Override
    public final QuizResult run(Map<String, String> params) {
        RunContext ctx = new RunContext(model);
        long start = System.currentTimeMillis();
        Outcome outcome = execute(params, ctx);
        long millis = System.currentTimeMillis() - start;

        Map<String, String> inputs = new LinkedHashMap<>();
        for (Field field : fields()) {
            inputs.put(field.label(), param(params, field.name()));
        }
        return new QuizResult(UUID.randomUUID().toString().substring(0, 8), info(), inputs, outcome.theme(),
                outcome.quiz(), outcome.score(), millis, ctx.notes(),
                // The monitor listened to the whole run, now it writes the report.
                HtmlReportGenerator.generateReport(ctx.monitor()));
    }

    /** The submitted value, or the field's default when it is missing or blank. */
    protected String param(Map<String, String> params, String name) {
        String value = params.get(name);
        if (value != null && !value.isBlank()) {
            return value.strip();
        }
        return fields().stream()
                .filter(field -> field.name().equals(name))
                .map(Field::value)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown field " + name));
    }

    /** Reads the quiz an agent left in the scope. */
    protected static Quiz quizFrom(AgenticScope scope, String key) {
        Object value = scope.readState(key);
        if (value instanceof Quiz quiz) {
            return quiz;
        }
        throw new IllegalStateException("No quiz under '" + key + "' in the scope, found: " + value);
    }

    /** The score the checker left in the scope, or null if no checker ran. */
    protected static Double scoreFrom(AgenticScope scope) {
        return scope.readState("score") instanceof Number number ? number.doubleValue() : null;
    }

    /** One note with the agents that ran, in order. Shows what a model or a planner decided. */
    protected static void noteCalls(RunContext ctx, AgenticScope scope) {
        List<String> names = scope.agentInvocations().stream()
                .filter(call -> !call.skipped())
                .map(AgentInvocation::agentName)
                .toList();
        ctx.note("Agents called, in order: " + String.join(" → ", names));

        // A rewrite after the last fact check means the shown score is for the quiz before the rewrite.
        int lastCheck = names.lastIndexOf("check");
        boolean rewrittenAfter = lastCheck >= 0 && names.subList(lastCheck + 1, names.size()).stream()
                .anyMatch(name -> name.equals("fix") || name.equals("finish"));
        if (rewrittenAfter) {
            ctx.note("The fact check score is from before the last rewrite. The rewritten quiz was not scored again.");
        }
    }
}
