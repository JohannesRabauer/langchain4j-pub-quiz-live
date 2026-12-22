package quiz;

import java.util.List;
import java.util.Map;

/** One way of wiring the quiz agents. The page lists all steps, so a test can plug in a stub. */
public interface QuizStep {

    StepInfo info();

    /** The inputs of the form, with their default values. */
    List<Field> fields();

    /** Runs the agent system. The params hold the submitted values by field name. */
    QuizResult run(Map<String, String> params);
}
