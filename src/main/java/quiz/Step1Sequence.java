package quiz;

import dev.langchain4j.agentic.AgenticServices;
import dev.langchain4j.agentic.UntypedAgent;
import dev.langchain4j.agentic.observability.AgentMonitor;
import dev.langchain4j.model.chat.ChatModel;

import java.util.Map;

/** Step 1: the order is fixed in code. Theme, question, fact check, host script. */
public final class Step1Sequence {

    public static void run() throws Exception {
        ChatModel model = Models.base();
        AgentMonitor monitor = new AgentMonitor();

        var themePicker = AgenticServices.agentBuilder(Agents.ThemePicker.class).chatModel(model).build();
        var questionWriter = AgenticServices.agentBuilder(Agents.QuestionWriter.class).chatModel(model).build();
        var factChecker = AgenticServices.agentBuilder(Agents.FactChecker.class).chatModel(model).build();
        var hostScript = AgenticServices.agentBuilder(Agents.CheckedHostScript.class).chatModel(model).build();

        UntypedAgent quizMaster = AgenticServices.sequenceBuilder()
                .subAgents(themePicker, questionWriter, factChecker, hostScript)
                .listener(monitor)
                .outputKey("script")
                .build();

        Object script = quizMaster.invoke(Map.of("request", "a music quiz", "difficulty", "medium"));
        System.out.println(script);
        Report.print("step1-sequence", monitor);
    }
}
