package quiz;

import io.quarkus.qute.RawString;
import io.quarkus.qute.TemplateData;

import java.util.List;
import java.util.Locale;

/** A run as the template sees it: percentages for the timeline bars, labels, and the script as HTML. */
@TemplateData
public record RunView(String id, String stepId, boolean running, boolean failed, boolean done, String error,
                      String elapsed, int calls, List<Row> rows, RawString resultHtml, boolean hasChecks) {

    private static final long MIN_SCALE_MS = 4_000;

    @TemplateData
    public record Row(boolean note, String name, String left, String width, String duration, boolean running,
                      boolean failed, String input, String output, boolean hasScore, String score,
                      String scoreClass, String scoreLabel) {
    }

    public static RunView of(RunState state) {
        boolean running = state.status() == RunState.Status.RUNNING;
        long elapsed = state.elapsedMs();
        // While it runs the scale keeps growing. When it is done the whole run fills the track.
        long scale = running ? Math.max(elapsed, MIN_SCALE_MS) : Math.max(elapsed, 1);

        List<Row> rows = state.entries().stream().map(entry -> row(entry, scale, elapsed)).toList();
        int calls = (int) state.entries().stream().filter(entry -> !entry.note).count();
        boolean hasChecks = rows.stream().anyMatch(Row::hasScore);
        RawString script = state.status() == RunState.Status.DONE ? Text.html(state.result()) : new RawString("");

        return new RunView(state.id(), state.step().id(), running, state.status() == RunState.Status.FAILED,
                state.status() == RunState.Status.DONE, state.error(), seconds(elapsed), calls, rows, script,
                hasChecks);
    }

    private static Row row(RunState.Entry entry, long scale, long elapsed) {
        boolean open = entry.endMs < 0;
        long end = open ? elapsed : entry.endMs;
        double left = 100.0 * entry.startMs / scale;
        double width = Math.max(0.8, 100.0 * (end - entry.startMs) / scale);
        if (left + width > 100) {
            width = Math.max(0.8, 100 - left);
        }
        Double score = isCheck(entry.name) && !open ? parseScore(entry.output) : null;
        return new Row(entry.note, entry.name, percent(left), percent(width), seconds(end - entry.startMs), open,
                entry.failed, entry.input, entry.output, score != null,
                score == null ? "" : String.format(Locale.ROOT, "%.2f", score),
                score == null ? "" : score >= 0.8 ? "good" : score >= 0.5 ? "mid" : "bad",
                score == null ? "" : score >= 0.8 ? "passes" : score >= 0.5 ? "doubtful" : "fails");
    }

    private static boolean isCheck(String name) {
        return name.startsWith("check");
    }

    private static Double parseScore(String output) {
        try {
            return Double.parseDouble(output.strip());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String percent(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private static String seconds(long ms) {
        return String.format(Locale.ROOT, "%.1f s", ms / 1000.0);
    }
}
