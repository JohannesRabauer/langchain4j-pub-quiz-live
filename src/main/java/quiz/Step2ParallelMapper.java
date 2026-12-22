package quiz;

import dev.langchain4j.agentic.AgenticServices;
import dev.langchain4j.agentic.scope.AgenticScope;
import dev.langchain4j.model.chat.ChatModel;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/** Step 2: the same question writer runs once per category, all at the same time. */
public class Step2ParallelMapper extends AbstractQuizStep {

    public Step2ParallelMapper(ChatModel model) {
        super(model);
    }

    @Override
    public StepInfo info() {
        return new StepInfo("parallel-mapper", 2, "Parallel mapper", "parallelMapperBuilder()", "Your code decides",
                "One question writer, started once per category, all at the same time. Then the host agent writes a welcome for the round.",
                "The writers overlap in the report's timeline. That is the time you save. There is no fact check in this step.");
    }

    @Override
    public List<Field> fields() {
        return List.of(Field.text("categories", "Categories", "music, geography, science, film, history",
                "Separate with commas. One question writer runs per category."));
    }

    @Override
    protected Outcome execute(Map<String, String> params, RunContext ctx) {
        List<String> categories = Arrays.stream(param(params, "categories").split(","))
                .map(String::strip).filter(category -> !category.isEmpty()).toList();

        var writer = AgenticServices.agentBuilder(Agents.CategoryQuestionWriter.class).chatModel(ctx.model()).build();
        var intro = AgenticServices.agentBuilder(Agents.RoundIntro.class).chatModel(ctx.model()).build();

        // The mapper calls its subagent once for every item of the "categories" list.
        var questions = AgenticServices.parallelMapperBuilder(Agents.CategoryRound.class)
                .subAgents(writer)
                .itemsProvider("categories")
                .outputKey("questions")
                .build();

        var quizMaster = AgenticServices.sequenceBuilder()
                .subAgents(questions, intro)
                .outputKey("intro")
                .listener(ctx.monitor())
                .build();

        AgenticScope scope = quizMaster.invokeWithAgenticScope(Map.of("categories", categories)).agenticScope();
        @SuppressWarnings("unchecked")
        List<McQuestion> written = (List<McQuestion>) scope.readState("questions");
        String theme = String.join(", ", categories);
        return new Outcome(theme, new Quiz("Mixed round", String.valueOf(scope.readState("intro")), written), null);
    }
}
