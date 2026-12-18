package quiz;

import dev.langchain4j.agentic.Agent;
import dev.langchain4j.agentic.AgenticServices;
import dev.langchain4j.agentic.UntypedAgent;
import dev.langchain4j.agentic.observability.AgentMonitor;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.service.V;

import java.util.List;
import java.util.Map;

/** Step 2: the same question writer runs once per category, at the same time. */
public final class Step2ParallelMapper {

    public interface CategoryRound {
        @Agent
        List<String> write(@V("categories") List<String> categories);
    }

    public static void run() throws Exception {
        ChatModel model = Models.base();
        AgentMonitor monitor = new AgentMonitor();

        var writer = AgenticServices.agentBuilder(Agents.CategoryQuestionWriter.class).chatModel(model).build();
        var roundScript = AgenticServices.agentBuilder(Agents.RoundScript.class).chatModel(model).build();

        var questions = AgenticServices.parallelMapperBuilder(CategoryRound.class)
                .subAgents(writer)
                .itemsProvider("categories")
                .outputKey("questions")
                .build();

        UntypedAgent quizMaster = AgenticServices.sequenceBuilder()
                .subAgents(questions, roundScript)
                .listener(monitor)
                .outputKey("script")
                .build();

        Object script = quizMaster.invoke(Map.of("categories", List.of("music", "geography", "science", "film")));
        System.out.println(script);
        Report.print("step2-parallel-mapper", monitor);
    }
}
