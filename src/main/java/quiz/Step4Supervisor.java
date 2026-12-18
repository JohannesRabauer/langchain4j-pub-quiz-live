package quiz;

import dev.langchain4j.agentic.AgenticServices;
import dev.langchain4j.agentic.observability.AgentMonitor;
import dev.langchain4j.agentic.supervisor.SupervisorAgent;
import dev.langchain4j.agentic.supervisor.SupervisorResponseStrategy;
import dev.langchain4j.model.chat.ChatModel;

/** Step 4: no fixed order. A model reads the request and decides which agent runs next. */
public final class Step4Supervisor {

    public static void run(String request) throws Exception {
        ChatModel model = Models.base();
        AgentMonitor monitor = new AgentMonitor();

        var themePicker = AgenticServices.agentBuilder(Agents.ThemePicker.class).chatModel(model).build();
        var roundWriter = AgenticServices.agentBuilder(Agents.RoundWriter.class).chatModel(model).build();
        var roundChecker = AgenticServices.agentBuilder(Agents.RoundChecker.class).chatModel(model).build();
        var roundScript = AgenticServices.agentBuilder(Agents.RoundHostScript.class).chatModel(model).build();

        SupervisorAgent quizMaster = AgenticServices.supervisorBuilder()
                .chatModel(model)
                .subAgents(themePicker, roundWriter, roundChecker, roundScript)
                .responseStrategy(SupervisorResponseStrategy.LAST)
                .listener(monitor)
                .build();

        System.out.println("Request: " + request);
        System.out.println(quizMaster.invoke(request));
        Report.print("step4-supervisor", monitor);
    }
}
