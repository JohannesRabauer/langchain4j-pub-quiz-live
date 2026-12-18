package quiz;

import dev.langchain4j.agentic.AgenticServices;
import dev.langchain4j.agentic.UntypedAgent;
import dev.langchain4j.agentic.observability.AgentMonitor;
import dev.langchain4j.model.chat.ChatModel;

import java.util.Map;

/** Step 3: rewrite the question until the fact checker gives at least 0.9, at most three rounds. */
public final class Step3Loop {

    public static void run() throws Exception {
        ChatModel model = Models.base();
        AgentMonitor monitor = new AgentMonitor();

        var themePicker = AgenticServices.agentBuilder(Agents.ThemePicker.class).chatModel(model).build();
        var questionWriter = AgenticServices.agentBuilder(Agents.QuestionWriter.class).chatModel(model).build();
        var factChecker = AgenticServices.agentBuilder(Agents.FactChecker.class).chatModel(model).build();
        var questionFixer = AgenticServices.agentBuilder(Agents.QuestionFixer.class).chatModel(model).build();
        var hostScript = AgenticServices.agentBuilder(Agents.HostScript.class).chatModel(model).build();

        UntypedAgent checkLoop = AgenticServices.loopBuilder()
                .subAgents(factChecker, questionFixer)
                .maxIterations(3)
                .exitCondition(scope -> scope.readState("score", 0.0) >= 0.9)
                .build();

        UntypedAgent quizMaster = AgenticServices.sequenceBuilder()
                .subAgents(themePicker, questionWriter, checkLoop, hostScript)
                .listener(monitor)
                .outputKey("script")
                .build();

        // A theme with a few traps, so the checker has something to find.
        Object script = quizMaster.invoke(Map.of("request", "tricky trivia about world records", "difficulty", "hard"));
        System.out.println(script);
        Report.print("step3-loop", monitor);
    }
}
