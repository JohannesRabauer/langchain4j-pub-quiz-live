package quiz;

import dev.langchain4j.agentic.AgenticServices;
import dev.langchain4j.agentic.UntypedAgent;
import dev.langchain4j.agentic.observability.AgentMonitor;
import dev.langchain4j.model.chat.ChatModel;

import java.util.Map;

/** Step 6: our own Planner, a difficulty ramp from easy to hard that rewrites only the weakest question. */
public final class Step6DifficultyRamp {

    private static final String[] LEVELS = {
            "1 of 5: everyone knows it",
            "2 of 5: easy",
            "3 of 5: medium",
            "4 of 5: hard",
            "5 of 5: very hard, even for enthusiasts"
    };

    public static void run() throws Exception {
        ChatModel model = Models.base();
        AgentMonitor monitor = new AgentMonitor();

        var hostScript = AgenticServices.agentBuilder(Agents.RampScript.class).chatModel(model).build();

        var agents = new java.util.ArrayList<dev.langchain4j.agentic.planner.AgentInstance>();
        for (int i = 1; i <= 5; i++) {
            agents.add((dev.langchain4j.agentic.planner.AgentInstance) AgenticServices.agentBuilder()
                    .chatModel(model)
                    .name("writer" + i)
                    .description("Writes quiz question " + i + " at difficulty " + LEVELS[i - 1])
                    .userMessage("""
                            Write one pub quiz question about {{theme}}, difficulty level %s.
                            Put the question on the first line and the correct answer on a second line starting with "Answer:".
                            Return only those two lines.
                            """.formatted(LEVELS[i - 1]))
                    .inputKey(String.class, "theme")
                    .outputKey("q" + i)
                    .build());
            agents.add((dev.langchain4j.agentic.planner.AgentInstance) AgenticServices.agentBuilder()
                    .chatModel(model)
                    .name("checker" + i)
                    .description("Fact-checks quiz question " + i)
                    .userMessage("""
                            You are a strict fact checker. Give this pub quiz question and its answer a score from 0.0 to 1.0.
                            Only give 1.0 if the answer is definitely correct and the question has exactly one correct answer.
                            Return only the score.

                            {{q%d}}
                            """.formatted(i))
                    .inputKey(String.class, "q" + i)
                    .returnType(Double.class)
                    .outputKey("s" + i)
                    .build());
        }
        agents.add((dev.langchain4j.agentic.planner.AgentInstance) hostScript);

        UntypedAgent quizMaster = AgenticServices.plannerBuilder()
                .subAgents(agents.toArray(new Object[0]))
                .outputKey("script")
                .planner(DifficultyRampPlanner::new)
                .listener(monitor)
                .build();

        Object script = quizMaster.invoke(Map.of("theme", "the history of video games"));
        System.out.println(script);
        Report.print("step6-difficulty-ramp", monitor);
    }
}
