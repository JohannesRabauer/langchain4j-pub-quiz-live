package quiz;

import dev.langchain4j.agentic.AgenticServices;
import dev.langchain4j.agentic.UntypedAgent;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.List;
import java.util.Map;

/** Step 3: check and rewrite until the score passes, or the rounds are used up. */
@ApplicationScoped
public class Step3Loop implements QuizStep {

    @Override
    public StepInfo info() {
        return new StepInfo("loop", 3, "Loop", "loopBuilder()", "Your code decides",
                "The fact checker scores the question, the fixer rewrites it, and the loop repeats until the score reaches the pass mark.",
                "What happens when the score never gets there? The loop ends after the last round and the script is written anyway.");
    }

    @Override
    public List<Field> fields() {
        return List.of(
                Field.text("request", "What kind of quiz?", "tricky trivia about world records",
                        "A vague request makes the writer invent things. Good for this step."),
                Field.select("difficulty", "Difficulty", "hard", "", "easy", "medium", "hard"),
                Field.number("passMark", "Pass mark", "0.9", "Score from 0 to 1 that ends the loop."),
                Field.number("rounds", "Rounds at most", "3", "maxIterations of the loop."));
    }

    @Override
    public String run(Map<String, String> params, RunContext ctx) {
        double passMark = Double.parseDouble(param(params, "passMark"));
        int rounds = Integer.parseInt(param(params, "rounds"));

        var themePicker = AgenticServices.agentBuilder(Agents.ThemePicker.class).chatModel(ctx.model()).build();
        var questionWriter = AgenticServices.agentBuilder(Agents.QuestionWriter.class).chatModel(ctx.model()).build();
        var factChecker = AgenticServices.agentBuilder(Agents.FactChecker.class).chatModel(ctx.model()).build();
        var questionFixer = AgenticServices.agentBuilder(Agents.QuestionFixer.class).chatModel(ctx.model()).build();
        var hostScript = AgenticServices.agentBuilder(Agents.HostScript.class).chatModel(ctx.model()).build();

        UntypedAgent checkLoop = AgenticServices.loopBuilder()
                .subAgents(factChecker, questionFixer)
                .maxIterations(rounds)
                .exitCondition(scope -> scope.readState("score", 0.0) >= passMark)
                .build();

        UntypedAgent quizMaster = AgenticServices.sequenceBuilder()
                .subAgents(themePicker, questionWriter, checkLoop, hostScript)
                .listener(ctx.listener())
                .outputKey("script")
                .build();

        return String.valueOf(quizMaster.invoke(Map.of(
                "request", param(params, "request"),
                "difficulty", param(params, "difficulty"))));
    }
}
