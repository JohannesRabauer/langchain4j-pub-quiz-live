package quiz;

import java.util.List;
import java.util.Map;

/** One way of wiring the quiz agents. Every step is a CDI bean, the page lists them all. */
public interface QuizStep {

    StepInfo info();

    List<Field> fields();

    /** Runs the agent system and returns the host script. Progress goes through the context. */
    String run(Map<String, String> params, RunContext context) throws Exception;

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
