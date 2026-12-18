package quiz;

import dev.langchain4j.agentic.AgenticServices;
import dev.langchain4j.agentic.UntypedAgent;
import dev.langchain4j.agentic.observability.AgentMonitor;
import dev.langchain4j.agentic.patterns.goap.GoalOrientedPlanner;
import dev.langchain4j.model.chat.ChatModel;

import java.util.Map;

/**
 * Step 5: only the goal ("script") is named. The planner works out from the inputs and outputs
 * of the agents which ones to call and in which order.
 */
public final class Step5GoalOriented {

    public static void run() throws Exception {
        ChatModel model = Models.base();
        AgentMonitor monitor = new AgentMonitor();

        // The order of this list does not matter on purpose.
        var hostScript = AgenticServices.agentBuilder(Agents.CheckedHostScript.class).chatModel(model).build();
        var factChecker = AgenticServices.agentBuilder(Agents.FactChecker.class).chatModel(model).build();
        var questionWriter = AgenticServices.agentBuilder(Agents.QuestionWriter.class).chatModel(model).build();
        var themePicker = AgenticServices.agentBuilder(Agents.ThemePicker.class).chatModel(model).build();

        UntypedAgent quizMaster = AgenticServices.plannerBuilder()
                .subAgents(hostScript, factChecker, questionWriter, themePicker)
                .outputKey("script")
                .planner(GoalOrientedPlanner::new)
                .listener(monitor)
                .build();

        Object script = quizMaster.invoke(Map.of("request", "a music quiz", "difficulty", "medium"));
        System.out.println(script);
        Report.print("step5-goal-oriented", monitor);
    }
}
