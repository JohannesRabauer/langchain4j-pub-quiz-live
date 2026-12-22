package quiz;

import dev.langchain4j.agentic.AgenticServices;
import dev.langchain4j.agentic.patterns.goap.GoalOrientedPlanner;
import dev.langchain4j.agentic.scope.AgenticScope;
import dev.langchain4j.model.chat.ChatModel;

import java.util.List;
import java.util.Map;

/**
 * Step 5: only the goal (the "finalQuiz" key) is named. The planner works out from the inputs and outputs of
 * the agents which ones to call and in which order. The order of the list below does not matter, on purpose.
 */
public class Step5GoalOriented extends AbstractQuizStep {

    public Step5GoalOriented(ChatModel model) {
        super(model);
    }

    @Override
    public StepInfo info() {
        return new StepInfo("goal-oriented", 5, "Goal-oriented", "GoalOrientedPlanner", "A planner decides",
                "You name the goal, the finished quiz. The planner reads what each agent needs and produces, and finds the shortest path.",
                "Nobody wrote the order down. The planner found it from the input and output names of the agents. The checker runs only because the finisher needs a score.");
    }

    @Override
    public List<Field> fields() {
        return List.of(
                Field.text("request", "What kind of quiz?", "a music quiz", ""),
                Field.select("difficulty", "Difficulty", "medium", "", "easy", "medium", "hard"));
    }

    @Override
    protected Outcome execute(Map<String, String> params, RunContext ctx) {
        var finisher = AgenticServices.agentBuilder(Agents.QuizFinisher.class).chatModel(ctx.model()).build();
        var quizChecker = AgenticServices.agentBuilder(Agents.QuizChecker.class).chatModel(ctx.model()).build();
        var quizWriter = AgenticServices.agentBuilder(Agents.QuizWriter.class).chatModel(ctx.model()).build();
        var themePicker = AgenticServices.agentBuilder(Agents.ThemePicker.class).chatModel(ctx.model()).build();

        var quizMaster = AgenticServices.plannerBuilder()
                .subAgents(finisher, quizChecker, quizWriter, themePicker)
                .outputKey("finalQuiz")
                .planner(GoalOrientedPlanner::new)
                .listener(ctx.monitor())
                .build();

        AgenticScope scope = quizMaster.invokeWithAgenticScope(Map.of(
                "request", param(params, "request"),
                "difficulty", param(params, "difficulty"))).agenticScope();

        noteCalls(ctx, scope);
        return new Outcome(scope.readState("theme", ""), quizFrom(scope, "finalQuiz"), scoreFrom(scope));
    }
}
