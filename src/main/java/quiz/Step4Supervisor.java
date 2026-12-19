package quiz;

import dev.langchain4j.agentic.AgenticServices;
import dev.langchain4j.agentic.supervisor.SupervisorAgent;
import dev.langchain4j.agentic.supervisor.SupervisorResponseStrategy;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.List;
import java.util.Map;

/** Step 4: no fixed order. A model reads the request and decides which agent runs next. */
@ApplicationScoped
public class Step4Supervisor implements QuizStep {

    @Override
    public StepInfo info() {
        return new StepInfo("supervisor", 4, "Supervisor", "supervisorBuilder()", "A model decides",
                "Four agents and one request in plain words. A supervisor model reads their descriptions and picks which one runs next.",
                "Which agents did it pick, and in which order? Run the same request twice and compare. The supervisor's own model calls cost tokens too.");
    }

    @Override
    public List<Field> fields() {
        return List.of(Field.text("request", "Request", "a 5-question music round",
                "Free text. Try asking for a different number of questions, or for no script at all."));
    }

    @Override
    public String run(Map<String, String> params, RunContext ctx) {
        var themePicker = AgenticServices.agentBuilder(Agents.ThemePicker.class).chatModel(ctx.model()).build();
        var roundWriter = AgenticServices.agentBuilder(Agents.RoundWriter.class).chatModel(ctx.model()).build();
        var roundChecker = AgenticServices.agentBuilder(Agents.RoundChecker.class).chatModel(ctx.model()).build();
        var roundScript = AgenticServices.agentBuilder(Agents.RoundHostScript.class).chatModel(ctx.model()).build();

        SupervisorAgent quizMaster = AgenticServices.supervisorBuilder()
                .chatModel(ctx.model())
                .subAgents(themePicker, roundWriter, roundChecker, roundScript)
                .responseStrategy(SupervisorResponseStrategy.LAST)
                .listener(ctx.listener())
                .build();

        return quizMaster.invoke(param(params, "request"));
    }
}
