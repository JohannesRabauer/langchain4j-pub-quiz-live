package quiz;

import dev.langchain4j.agentic.planner.Action;
import dev.langchain4j.agentic.planner.AgentInstance;
import dev.langchain4j.agentic.planner.InitPlanningContext;
import dev.langchain4j.agentic.planner.Planner;
import dev.langchain4j.agentic.planner.PlanningContext;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Our own pattern. Five question writers (writer1 easy ... writer5 hard) run in parallel, five checkers
 * score them in parallel. Then only the weakest question is rewritten and checked again, until every
 * score passes or the repair budget is used up. Last the host writes the script.
 */
public class DifficultyRampPlanner implements Planner {

    /** Pass mark. Override with -Dquiz.pass=1.01 to force the repair path. */
    private static final double PASS = Double.parseDouble(System.getProperty("quiz.pass", "0.8"));
    private static final int MAX_REPAIRS = 3;
    private static final int SLOTS = 5;

    private enum Phase {WRITE, CHECK, REWRITE, RECHECK, SCRIPT}

    private final Map<String, AgentInstance> byName = new HashMap<>();
    private Phase phase;
    private int pending;
    private int repairs;
    private int weakest;

    @Override
    public void init(InitPlanningContext context) {
        context.subagents().forEach(agent -> byName.put(agent.name(), agent));
    }

    @Override
    public Action firstAction(PlanningContext context) {
        phase = Phase.WRITE;
        return callAll("writer");
    }

    @Override
    public Action nextAction(PlanningContext context) {
        // Called once per finished subagent. While a parallel batch is still running, wait.
        if (--pending > 0) {
            return noOp();
        }
        return switch (phase) {
            case WRITE -> {
                phase = Phase.CHECK;
                yield callAll("checker");
            }
            case CHECK, RECHECK -> decideAfterCheck(context);
            case REWRITE -> {
                phase = Phase.RECHECK;
                yield callOne("checker" + weakest);
            }
            case SCRIPT -> done();
        };
    }

    private Action decideAfterCheck(PlanningContext context) {
        weakest = 1;
        double lowest = Double.MAX_VALUE;
        for (int i = 1; i <= SLOTS; i++) {
            double score = context.agenticScope().readState("s" + i, 0.0);
            if (score < lowest) {
                lowest = score;
                weakest = i;
            }
        }
        if (lowest >= PASS || repairs >= MAX_REPAIRS) {
            System.out.printf(java.util.Locale.ROOT, "Planner: weakest question is %d with %.2f, writing the script%n", weakest, lowest);
            phase = Phase.SCRIPT;
            return callOne("host");
        }
        repairs++;
        System.out.printf(java.util.Locale.ROOT, "Planner: question %d scored %.2f, rewriting only that one (repair %d)%n",
                weakest, lowest, repairs);
        phase = Phase.REWRITE;
        return callOne("writer" + weakest);
    }

    private Action callAll(String prefix) {
        List<AgentInstance> agents = new ArrayList<>();
        for (int i = 1; i <= SLOTS; i++) {
            agents.add(byName.get(prefix + i));
        }
        pending = agents.size();
        return call(agents);
    }

    private Action callOne(String name) {
        pending = 1;
        return call(byName.get(name));
    }
}
