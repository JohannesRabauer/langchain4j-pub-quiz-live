package quiz;

import dev.langchain4j.model.chat.ChatModel;
import io.quarkus.arc.All;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.jboss.logging.Logger;

import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Starts runs on their own thread and keeps the last few so the page can poll them. */
@ApplicationScoped
public class RunService {

    private static final Logger LOG = Logger.getLogger(RunService.class);
    private static final int KEEP = 30;

    @Inject
    ChatModel model;

    @Inject
    @All
    List<QuizStep> steps;

    private final ExecutorService pool = Executors.newVirtualThreadPerTaskExecutor();
    private final Map<String, RunState> runs = Collections.synchronizedMap(new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, RunState> eldest) {
            return size() > KEEP;
        }
    });

    public List<QuizStep> steps() {
        return steps.stream().sorted(Comparator.comparingInt(step -> step.info().number())).toList();
    }

    public Optional<QuizStep> step(String id) {
        return steps.stream().filter(step -> step.info().id().equals(id)).findFirst();
    }

    public RunState start(QuizStep step, Map<String, String> params) {
        RunState state = new RunState(UUID.randomUUID().toString().substring(0, 8), step.info());
        runs.put(state.id(), state);
        RunContext context = new RunContext(model, state);
        pool.submit(() -> {
            try {
                LOG.debugf("Run %s of step %s with %s", state.id(), step.info().id(), params);
                state.done(step.run(params, context));
            } catch (Throwable t) {
                LOG.warn("Run " + state.id() + " failed", t);
                state.failed(t.getClass().getSimpleName() + ": " + t.getMessage());
            }
        });
        return state;
    }

    public Optional<RunState> find(String id) {
        return Optional.ofNullable(runs.get(id));
    }

    @PreDestroy
    void shutdown() {
        pool.shutdownNow();
    }
}
