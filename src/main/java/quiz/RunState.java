package quiz;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/** Everything the page needs to show about one run. Written by the agent threads, read by the poll requests. */
public final class RunState {

    public enum Status {RUNNING, DONE, FAILED}

    /** One line of the timeline: an agent call, or a note from a planner. Times are ms since the run started. */
    public static final class Entry {
        final boolean note;
        final String name;
        final long startMs;
        final String input;
        volatile long endMs = -1;
        volatile String output = "";
        volatile boolean failed;

        Entry(boolean note, String name, long startMs, String input) {
            this.note = note;
            this.name = name;
            this.startMs = startMs;
            this.input = input;
        }
    }

    private final String id;
    private final StepInfo step;
    private final long startNanos = System.nanoTime();
    private final List<Entry> entries = new CopyOnWriteArrayList<>();
    private final Map<String, Entry> open = new ConcurrentHashMap<>();
    private volatile Status status = Status.RUNNING;
    private volatile String result = "";
    private volatile String error = "";
    private volatile long endMs = -1;

    RunState(String id, StepInfo step) {
        this.id = id;
        this.step = step;
    }

    public String id() {
        return id;
    }

    public StepInfo step() {
        return step;
    }

    public Status status() {
        return status;
    }

    public String result() {
        return result;
    }

    public String error() {
        return error;
    }

    public List<Entry> entries() {
        return entries;
    }

    public long elapsedMs() {
        return endMs >= 0 ? endMs : nowMs();
    }

    private long nowMs() {
        return (System.nanoTime() - startNanos) / 1_000_000;
    }

    void callStarted(String agentId, String name, String input) {
        Entry entry = new Entry(false, name, nowMs(), input);
        open.put(agentId, entry);
        entries.add(entry);
    }

    void callFinished(String agentId, String output) {
        Entry entry = open.remove(agentId);
        if (entry != null) {
            entry.output = output;
            entry.endMs = nowMs();
        }
    }

    void callFailed(String agentId, String message) {
        Entry entry = open.remove(agentId);
        if (entry != null) {
            entry.output = message;
            entry.failed = true;
            entry.endMs = nowMs();
        }
    }

    void note(String text) {
        long now = nowMs();
        Entry entry = new Entry(true, text, now, "");
        entry.endMs = now;
        entries.add(entry);
    }

    void done(String script) {
        this.result = script;
        this.endMs = nowMs();
        this.status = Status.DONE;
    }

    void failed(String message) {
        this.error = message;
        this.endMs = nowMs();
        this.status = Status.FAILED;
    }
}
