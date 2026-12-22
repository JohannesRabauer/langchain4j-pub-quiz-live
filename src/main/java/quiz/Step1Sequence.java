package quiz;

import dev.langchain4j.agentic.AgenticServices;
import dev.langchain4j.agentic.scope.AgenticScope;
import dev.langchain4j.agentic.scope.ResultWithAgenticScope;
import dev.langchain4j.model.chat.ChatModel;

import java.util.List;
import java.util.Map;

/** Step 1: the order is fixed in code. Theme, then quiz, then fact check. Always. */
public class Step1Sequence extends AbstractQuizStep {

    public Step1Sequence(ChatModel model) {
        super(model);
    }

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
    protected Outcome execute(Map<String, String> params, RunContext ctx) {
        var themePicker = AgenticServices.agentBuilder(Agents.ThemePicker.class).chatModel(ctx.model()).build();
        var quizWriter = AgenticServices.agentBuilder(Agents.QuizWriter.class).chatModel(ctx.model()).build();
        var quizChecker = AgenticServices.agentBuilder(Agents.QuizChecker.class).chatModel(ctx.model()).build();

        QuizMaster quizMaster = AgenticServices.sequenceBuilder(QuizMaster.class)
                .subAgents(themePicker, quizWriter, quizChecker)
                .outputKey("quiz")
                .listener(ctx.monitor())
                .build();

        ResultWithAgenticScope<Quiz> result = quizMaster.makeQuiz(param(params, "request"), param(params, "difficulty"));

        // Every agent left its output in the scope under its outputKey.
        AgenticScope scope = result.agenticScope();
        return new Outcome(scope.readState("theme", ""), result.result(), scoreFrom(scope));
    }
}
