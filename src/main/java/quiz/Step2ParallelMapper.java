package quiz;

import dev.langchain4j.agentic.Agent;
import dev.langchain4j.agentic.AgenticServices;
import dev.langchain4j.agentic.UntypedAgent;
import dev.langchain4j.service.V;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/** Step 2: the same question writer runs once per category, all at the same time. */
@ApplicationScoped
public class Step2ParallelMapper implements QuizStep {

    public interface CategoryRound {
        @Agent
        List<String> write(@V("categories") List<String> categories);
    }

    @Override
    public StepInfo info() {
        return new StepInfo("parallel-mapper", 2, "Parallel mapper", "parallelMapperBuilder()", "Your code decides",
                "One question writer, started once per category, all at the same time. Then one agent writes the script for the whole round.",
                "The bars of the question writers overlap. That is the time you save.");
    }

    @Override
    public List<Field> fields() {
        return List.of(Field.text("categories", "Categories", "music, geography, science, film",
                "Separate with commas. One question writer runs per category."));
    }

    @Override
    public String run(Map<String, String> params, RunContext ctx) {
        List<String> categories = Arrays.stream(param(params, "categories").split(","))
                .map(String::strip).filter(category -> !category.isEmpty()).toList();

        var writer = AgenticServices.agentBuilder(Agents.CategoryQuestionWriter.class).chatModel(ctx.model()).build();
        var roundScript = AgenticServices.agentBuilder(Agents.RoundScript.class).chatModel(ctx.model()).build();

        var questions = AgenticServices.parallelMapperBuilder(CategoryRound.class)
                .subAgents(writer)
                .itemsProvider("categories")
                .outputKey("questions")
                .build();

        UntypedAgent quizMaster = AgenticServices.sequenceBuilder()
                .subAgents(questions, roundScript)
                .listener(ctx.listener())
                .outputKey("script")
                .build();

        return String.valueOf(quizMaster.invoke(Map.of("categories", categories)));
    }
}
