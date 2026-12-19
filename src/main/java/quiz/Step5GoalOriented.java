package quiz;

import dev.langchain4j.agentic.AgenticServices;
import dev.langchain4j.agentic.UntypedAgent;
import dev.langchain4j.agentic.patterns.goap.GoalOrientedPlanner;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.List;
import java.util.Map;

/**
 * Step 5: only the goal ("script") is named. The planner works out from the inputs and outputs of the
 * agents which ones to call and in which order. The order of the list below does not matter on purpose.
 */
@ApplicationScoped
public class Step5GoalOriented implements QuizStep {

    @Override
    public StepInfo info() {
        return new StepInfo("goal-oriented", 5, "Goal-oriented", "GoalOrientedPlanner", "A planner decides",
                "You name the goal, the host script. The planner reads what each agent needs and produces, and finds the shortest path.",
                "Nobody wrote the order down. The planner found it from the input and output names of the agents.");
    }

    @Override
    public List<Field> fields() {
        return List.of(
                Field.text("request", "What kind of quiz?", "a music quiz", ""),
                Field.select("difficulty", "Difficulty", "medium", "", "easy", "medium", "hard"));
    }

    @Override
    public String run(Map<String, String> params, RunContext ctx) {
        var hostScript = AgenticServices.agentBuilder(Agents.CheckedHostScript.class).chatModel(ctx.model()).build();
        var factChecker = AgenticServices.agentBuilder(Agents.FactChecker.class).chatModel(ctx.model()).build();
        var questionWriter = AgenticServices.agentBuilder(Agents.QuestionWriter.class).chatModel(ctx.model()).build();
        var themePicker = AgenticServices.agentBuilder(Agents.ThemePicker.class).chatModel(ctx.model()).build();

        UntypedAgent quizMaster = AgenticServices.plannerBuilder()
                .subAgents(hostScript, factChecker, questionWriter, themePicker)
                .outputKey("script")
                .planner(GoalOrientedPlanner::new)
                .listener(ctx.listener())
                .build();

        return String.valueOf(quizMaster.invoke(Map.of(
                "request", param(params, "request"),
                "difficulty", param(params, "difficulty"))));
    }
}
