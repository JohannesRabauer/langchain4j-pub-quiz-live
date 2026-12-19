package quiz;

import dev.langchain4j.agentic.AgenticServices;
import dev.langchain4j.agentic.UntypedAgent;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.List;
import java.util.Map;

/** Step 1: the order is fixed in code. */
@ApplicationScoped
public class Step1Sequence implements QuizStep {

    @Override
    public StepInfo info() {
        return new StepInfo("sequence", 1, "Sequence", "sequenceBuilder()", "Your code decides",
                "Three agents, always in the same order: pick a theme, write a quiz of five questions, fact-check it.",
                "The order never changes, whatever the request says. Each agent reads what the one before it wrote. The checker only scores, nothing is fixed here.");
    }

    @Override
    public List<Field> fields() {
        return List.of(
                Field.text("request", "What kind of quiz?", "a music quiz", "Any request, the theme agent turns it into a theme."),
                Field.select("difficulty", "Difficulty", "medium", "", "easy", "medium", "hard"));
    }

    @Override
    public Quiz run(Map<String, String> params, RunContext ctx) {
        var themePicker = AgenticServices.agentBuilder(Agents.ThemePicker.class).chatModel(ctx.model()).build();
        var quizWriter = AgenticServices.agentBuilder(Agents.QuizWriter.class).chatModel(ctx.model()).build();
        var quizChecker = AgenticServices.agentBuilder(Agents.QuizChecker.class).chatModel(ctx.model()).build();

        UntypedAgent quizMaster = AgenticServices.sequenceBuilder()
                .subAgents(themePicker, quizWriter, quizChecker)
                .listener(ctx.listener())
                .outputKey("quiz")
                .build();

        return quizFrom(scopeOf(quizMaster, Map.of(
                "request", param(params, "request"),
                "difficulty", param(params, "difficulty"))), "quiz");
    }
}
