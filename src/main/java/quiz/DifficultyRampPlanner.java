package quiz;

import dev.langchain4j.agentic.planner.Action;
import dev.langchain4j.agentic.planner.AgentInstance;
import dev.langchain4j.agentic.planner.InitPlanningContext;
import dev.langchain4j.agentic.planner.Planner;
import dev.langchain4j.agentic.planner.PlanningContext;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Our own pattern, a difficulty ramp. The five questions are written in parallel, one per level, and
 * scored in parallel. Then only the weakest question is rewritten and scored again, until every score
 * passes or the repair budget is used up. Last the host writes the welcome.
 *
 * <p>The planner finds its subagents by output key: questions, scores, rewritten, score and intro.
 */
public class DifficultyRampPlanner implements Planner {

    /** The five levels, easy to hard. */
    public static final List<String> LEVELS = List.of(
            "1 of 5: everyone knows it",
            "2 of 5: easy",
            "3 of 5: medium",
            "4 of 5: hard",
            "5 of 5: very hard, even for enthusiasts");

    /** One instruction per level, with the theme in it, as the mapper hands each writer a single item. */
    public static List<String> assignments(String theme) {
        return LEVELS.stream().map(level -> "Theme: " + theme + ". Difficulty level " + level + ".").toList();
    }

    private enum Phase {WRITE, CHECK, REWRITE, RECHECK, SCRIPT}

    private final double passMark;
    private final int maxRepairs;
    private final Consumer<String> notes;
    private final Map<String, AgentInstance> byOutputKey = new HashMap<>();
    private Phase phase;
    private int repairs;
    private int weakest;

    /**
     * @param passMark   a question passes with this score or higher. Above 1.0 nothing ever passes.
     * @param maxRepairs how many times the weakest question may be rewritten
     * @param notes      gets one line per decision, the page shows them in the timeline
     */
    public DifficultyRampPlanner(double passMark, int maxRepairs, Consumer<String> notes) {
        this.passMark = passMark;
        this.maxRepairs = maxRepairs;
        this.notes = notes;
    }

    @Override
    public void init(InitPlanningContext context) {
        context.subagents().forEach(agent -> byOutputKey.put(agent.outputKey(), agent));
    }

    @Override
    public Action firstAction(PlanningContext context) {
        phase = Phase.WRITE;
        return call(byOutputKey.get("questions"));
    }

    @Override
    public Action nextAction(PlanningContext context) {
        var scope = context.agenticScope();
        return switch (phase) {
            case WRITE -> {
                phase = Phase.CHECK;
                yield call(byOutputKey.get("scores"));
            }
            case CHECK -> decide(context);
            case REWRITE -> {
                // Put the new question in its place, then score only that one.
                List<McQuestion> questions = new ArrayList<>(scope.readState("questions", List.<McQuestion>of()));
                McQuestion rewritten = (McQuestion) scope.readState("rewritten");
                questions.set(weakest, rewritten);
                scope.writeState("questions", questions);
                scope.writeState("question", rewritten);
                phase = Phase.RECHECK;
                yield call(byOutputKey.get("score"));
            }
            case RECHECK -> {
                List<Double> scores = new ArrayList<>(scores(context));
                scores.set(weakest, number(scope.readState("score", (Object) 0.0)));
                scope.writeState("scores", scores);
                yield decide(context);
            }
            case SCRIPT -> done();
        };
    }

    private Action decide(PlanningContext context) {
        List<Double> scores = scores(context);
        weakest = 0;
        for (int i = 1; i < scores.size(); i++) {
            if (scores.get(i) < scores.get(weakest)) {
                weakest = i;
            }
        }
        double lowest = scores.get(weakest);
        if (lowest >= passMark || repairs >= maxRepairs) {
            notes.accept(String.format(Locale.ROOT, "Weakest is question %d with %.2f. Writing the script.",
                    weakest + 1, lowest));
            phase = Phase.SCRIPT;
            return call(byOutputKey.get("intro"));
        }
        repairs++;
        notes.accept(String.format(Locale.ROOT, "Question %d scored %.2f. Rewriting only that one (repair %d of %d).",
                weakest + 1, lowest, repairs, maxRepairs));
        context.agenticScope().writeState("level",
                assignments(context.agenticScope().readState("theme", "")).get(weakest));
        phase = Phase.REWRITE;
        return call(byOutputKey.get("rewritten"));
    }

    private static List<Double> scores(PlanningContext context) {
        List<?> raw = context.agenticScope().readState("scores", List.of());
        return raw.stream().map(DifficultyRampPlanner::number).toList();
    }

    private static double number(Object value) {
        return value instanceof Number number ? number.doubleValue() : 0.0;
    }
}
