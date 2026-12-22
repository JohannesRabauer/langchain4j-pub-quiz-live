package quiz;

import dev.langchain4j.agentic.AgenticServices;
import dev.langchain4j.agentic.scope.AgenticScope;
import dev.langchain4j.model.chat.ChatModel;

import java.util.List;
import java.util.Map;

/** Step 6: our own Planner. A difficulty ramp from easy to hard that rewrites only the weakest question. */
public class Step6DifficultyRamp extends AbstractQuizStep {

    public Step6DifficultyRamp(ChatModel model) {
        super(model);
    }

    @Override
    public StepInfo info() {
        return new StepInfo("planner", 6, "Our own Planner", "Planner", "Our code decides, as a Planner",
                "Five questions, easy to hard, written and scored in parallel. Only the weakest question is rewritten and scored again. Then the host welcomes the teams.",
                "Set the pass mark above 1.0 and nothing passes: you see the repair path, and that the other four questions are left alone.");
    }

    @Override
    public List<Field> fields() {
        return List.of(
                Field.text("theme", "Theme", "the history of video games", ""),
                Field.number("passMark", "Pass mark", "0.8", "Try 1.01 to force the repair path."),
                Field.number("repairs", "Repairs at most", "3", "How often the weakest question may be rewritten."));
    }

    @Override
    protected Outcome execute(Map<String, String> params, RunContext ctx) {
        double passMark = Double.parseDouble(param(params, "passMark"));
        int repairs = Integer.parseInt(param(params, "repairs"));

        // Mapper agents need their own subagent instances, so the writer and the checker are built twice.
        var writeAll = AgenticServices.parallelMapperBuilder(Agents.WriteAll.class)
                .subAgents(AgenticServices.agentBuilder(Agents.LevelQuestionWriter.class).chatModel(ctx.model()).build())
                .itemsProvider("levels")
                .outputKey("questions")
                .build();
        var checkAll = AgenticServices.parallelMapperBuilder(Agents.CheckAll.class)
                .subAgents(AgenticServices.agentBuilder(Agents.QuestionChecker.class).chatModel(ctx.model()).build())
                .itemsProvider("questions")
                .outputKey("scores")
                .build();
        var rewriteOne = AgenticServices.agentBuilder(Agents.LevelQuestionWriter.class)
                .chatModel(ctx.model()).outputKey("rewritten").build();
        var checkOne = AgenticServices.agentBuilder(Agents.QuestionChecker.class)
                .chatModel(ctx.model()).outputKey("score").build();
        var intro = AgenticServices.agentBuilder(Agents.RoundIntro.class).chatModel(ctx.model()).build();

        var quizMaster = AgenticServices.plannerBuilder()
                .subAgents(writeAll, checkAll, rewriteOne, checkOne, intro)
                .outputKey("intro")
                .planner(() -> new DifficultyRampPlanner(passMark, repairs, ctx::note))
                .listener(ctx.monitor())
                .build();

        String theme = param(params, "theme");
        AgenticScope scope = quizMaster.invokeWithAgenticScope(Map.of(
                "theme", theme,
                "levels", DifficultyRampPlanner.assignments(theme))).agenticScope();

        @SuppressWarnings("unchecked")
        List<McQuestion> questions = (List<McQuestion>) scope.readState("questions");
        List<?> scores = scope.readState("scores", List.of());
        Double worst = scores.stream().filter(Number.class::isInstance)
                .mapToDouble(value -> ((Number) value).doubleValue()).min().stream().boxed().findFirst().orElse(null);
        Quiz quiz = new Quiz("Difficulty ramp", String.valueOf(scope.readState("intro")), questions);
        return new Outcome(theme, quiz, worst);
    }
}
