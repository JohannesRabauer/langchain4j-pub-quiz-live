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
        List<McQuestion> write(@V("categories") List<String> categories);
    }

    @Override
    public StepInfo info() {
        return new StepInfo("parallel-mapper", 2, "Parallel mapper", "parallelMapperBuilder()", "Your code decides",
                "One question writer, started once per category, all at the same time. Then the host agent writes a welcome for the round.",
                "The bars of the question writers overlap. That is the time you save.");
    }

    @Override
    public List<Field> fields() {
        return List.of(Field.text("categories", "Categories", "music, geography, science, film, history",
                "Separate with commas. One question writer runs per category."));
    }

    @Override
    public Quiz run(Map<String, String> params, RunContext ctx) {
        List<String> categories = Arrays.stream(param(params, "categories").split(","))
                .map(String::strip).filter(category -> !category.isEmpty()).toList();

        var writer = AgenticServices.agentBuilder(Agents.CategoryQuestionWriter.class).chatModel(ctx.model()).build();
        var intro = AgenticServices.agentBuilder(Agents.RoundIntro.class).chatModel(ctx.model()).build();

        var questions = AgenticServices.parallelMapperBuilder(CategoryRound.class)
                .subAgents(writer)
                .itemsProvider("categories")
                .outputKey("questions")
                .build();

        UntypedAgent quizMaster = AgenticServices.sequenceBuilder()
                .subAgents(questions, intro)
                .listener(ctx.listener())
                .outputKey("intro")
                .build();

        var scope = scopeOf(quizMaster, Map.of("categories", categories));
        @SuppressWarnings("unchecked")
        List<McQuestion> written = (List<McQuestion>) scope.readState("questions");
        return new Quiz("Mixed round: " + String.join(", ", categories), String.valueOf(scope.readState("intro")), written);
    }
}
