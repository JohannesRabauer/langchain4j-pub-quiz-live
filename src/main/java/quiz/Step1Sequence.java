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
                "Four agents, always in the same order: pick a theme, write a question, fact-check it, write the host script.",
                "The order never changes, whatever the request says. Each agent reads what the one before it wrote.");
    }

    @Override
    public List<Field> fields() {
        return List.of(
                Field.text("request", "What kind of quiz?", "a music quiz", "Any request, the theme agent turns it into a theme."),
                Field.select("difficulty", "Difficulty", "medium", "", "easy", "medium", "hard"));
    }

    @Override
    public String run(Map<String, String> params, RunContext ctx) {
        var themePicker = AgenticServices.agentBuilder(Agents.ThemePicker.class).chatModel(ctx.model()).build();
        var questionWriter = AgenticServices.agentBuilder(Agents.QuestionWriter.class).chatModel(ctx.model()).build();
        var factChecker = AgenticServices.agentBuilder(Agents.FactChecker.class).chatModel(ctx.model()).build();
        var hostScript = AgenticServices.agentBuilder(Agents.CheckedHostScript.class).chatModel(ctx.model()).build();

        UntypedAgent quizMaster = AgenticServices.sequenceBuilder()
                .subAgents(themePicker, questionWriter, factChecker, hostScript)
                .listener(ctx.listener())
                .outputKey("script")
                .build();

        return String.valueOf(quizMaster.invoke(Map.of(
                "request", param(params, "request"),
                "difficulty", param(params, "difficulty"))));
    }
}
