package quiz;

import dev.langchain4j.agentic.AgenticServices;
import dev.langchain4j.agentic.scope.AgenticScope;
import dev.langchain4j.agentic.supervisor.SupervisorResponseStrategy;
import dev.langchain4j.model.chat.ChatModel;

import java.util.List;
import java.util.Map;

/** Step 4: no fixed order. A model reads the request and decides which agent runs next. */
public class Step4Supervisor extends AbstractQuizStep {

    public Step4Supervisor(ChatModel model) {
        super(model);
    }

    @Override
    public StepInfo info() {
        return new StepInfo("supervisor", 4, "Supervisor", "supervisorBuilder()", "A model decides",
                "Four agents and one request in plain words. A supervisor model reads their descriptions and picks which one runs next.",
                "Which agents did it pick, and in which order? Run the same request twice and compare. The supervisor's own model calls cost tokens too.");
    }

    @Override
    public List<Field> fields() {
        return List.of(Field.text("request", "Request", "a 6-question music round",
                "Free text. Try asking for a different number of questions, or for a fact check."));
    }

    @Override
    protected Outcome execute(Map<String, String> params, RunContext ctx) {
        var themePicker = AgenticServices.agentBuilder(Agents.ThemePicker.class).chatModel(ctx.model()).build();
        var roundWriter = AgenticServices.agentBuilder(Agents.RoundWriter.class).chatModel(ctx.model()).build();
        var quizChecker = AgenticServices.agentBuilder(Agents.QuizChecker.class).chatModel(ctx.model()).build();
        var quizFixer = AgenticServices.agentBuilder(Agents.QuizFixer.class).chatModel(ctx.model()).build();

        var quizMaster = AgenticServices.supervisorBuilder()
                .chatModel(ctx.model())
                .subAgents(themePicker, roundWriter, quizChecker, quizFixer)
                // We want the quiz from the scope, not the supervisor's chatty summary.
                .responseStrategy(SupervisorResponseStrategy.LAST)
                .listener(ctx.monitor())
                .build();

        AgenticScope scope = quizMaster.invokeWithAgenticScope(param(params, "request")).agenticScope();

        noteCalls(ctx, scope);
        Quiz quiz = quizFrom(scope, "quiz");
        String theme = scope.readState("theme", quiz.title());
        return new Outcome(theme, quiz, scoreFrom(scope));
    }
}
