package quiz;

import java.util.List;
import java.util.Map;

/** One way of wiring the quiz agents. Every step is a CDI bean, the page lists them all. */
public interface QuizStep {

    StepInfo info();

    List<Field> fields();

    /** Runs the agent system and returns the finished quiz. Progress goes through the context. */
    Quiz run(Map<String, String> params, RunContext context) throws Exception;

    /** Runs an untyped agent and hands back its scope, where every agent left its output. */
    default dev.langchain4j.agentic.scope.AgenticScope scopeOf(dev.langchain4j.agentic.UntypedAgent agent, Map<String, Object> input) {
        return ((dev.langchain4j.agentic.scope.ResultWithAgenticScope<?>) agent.invokeWithAgenticScope(input)).agenticScope();
    }

    default Quiz quizFrom(dev.langchain4j.agentic.scope.AgenticScope scope, String key) {
        Object value = scope.readState(key);
        if (value instanceof Quiz quiz) {
            return quiz;
        }
        throw new IllegalStateException("No quiz under '" + key + "' in the scope, found: " + value);
    }

    default String param(Map<String, String> params, String name) {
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
}
