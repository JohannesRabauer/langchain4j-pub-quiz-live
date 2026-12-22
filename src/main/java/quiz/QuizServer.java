package quiz;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Executors;

/**
 * The web side, on the JDK's own HTTP server.
 * GET / and GET /steps/{id} show the form of a step, POST /steps/{id} runs the agents and redirects to
 * GET /quiz/{id}, GET /report/{id} is the AgentMonitor's HTML report of that run.
 */
public final class QuizServer {

    private static final int KEEP = 30;

    private final List<QuizStep> steps;
    private final Templates templates = new Templates();
    private final Map<String, QuizResult> results = Collections.synchronizedMap(new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, QuizResult> eldest) {
            return size() > KEEP;
        }
    });
    private HttpServer server;

    public QuizServer(List<QuizStep> steps) {
        this.steps = steps.stream().sorted(Comparator.comparingInt(step -> step.info().number())).toList();
    }

    /** Starts on the given port, 0 for any free port. Listens on this machine only. */
    public int start(int port) throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.createContext("/", this::route);
        server.start();
        return server.getAddress().getPort();
    }

    public void stop() {
        server.stop(0);
    }

    private void route(HttpExchange ex) throws IOException {
        try {
            String method = ex.getRequestMethod();
            String path = ex.getRequestURI().getPath();
            if (method.equals("GET") && path.equals("/")) {
                showForm(ex, steps.get(0), Map.of(), null, 200);
            } else if (path.startsWith("/steps/")) {
                Optional<QuizStep> step = step(path.substring("/steps/".length()));
                if (step.isEmpty()) {
                    send(ex, 404, "text/plain", "Unknown step");
                } else if (method.equals("GET")) {
                    showForm(ex, step.get(), Map.of(), null, 200);
                } else if (method.equals("POST")) {
                    runStep(ex, step.get());
                } else {
                    send(ex, 405, "text/plain", "Method not allowed");
                }
            } else if (method.equals("GET") && path.startsWith("/quiz/")) {
                showResult(ex, path.substring("/quiz/".length()));
            } else if (method.equals("GET") && path.startsWith("/report/")) {
                showReport(ex, path.substring("/report/".length()));
            } else if (method.equals("GET") && path.equals("/css/quiz.css")) {
                sendResource(ex, "/static/quiz.css", "text/css");
            } else {
                send(ex, 404, "text/plain", "Not found");
            }
        } catch (RuntimeException e) {
            send(ex, 500, "text/plain", "Something went wrong: " + e.getMessage());
        } finally {
            ex.close();
        }
    }

    private Optional<QuizStep> step(String id) {
        return steps.stream().filter(step -> step.info().id().equals(id)).findFirst();
    }

    private void runStep(HttpExchange ex, QuizStep step) throws IOException {
        Map<String, String> params = parseForm(ex.getRequestBody());
        for (Field field : step.fields()) {
            if (field.isText() && params.getOrDefault(field.name(), "").isBlank()) {
                showForm(ex, step, params, "Please fill in: " + field.label(), 400);
                return;
            }
        }
        try {
            QuizResult result = step.run(params);
            results.put(result.id(), result);
            ex.getResponseHeaders().add("Location", "/quiz/" + result.id());
            ex.sendResponseHeaders(303, -1);
        } catch (IllegalArgumentException e) {
            // Typically a number the user typed that is not a number.
            showForm(ex, step, params, "That did not work: " + e.getMessage(), 400);
        } catch (RuntimeException e) {
            // The model may time out, the key may be wrong, the answer may not parse. Say so on the page.
            showForm(ex, step, params,
                    "The quiz master dropped the chalk: " + e.getClass().getSimpleName() + ": " + e.getMessage(), 502);
        }
    }

    private void showForm(HttpExchange ex, QuizStep step, Map<String, String> submitted, String error, int status)
            throws IOException {
        List<Field> fields = step.fields().stream()
                .map(field -> submitted.containsKey(field.name()) ? field.withValue(submitted.get(field.name())) : field)
                .toList();
        Map<String, Object> data = base(step.info());
        data.put("fields", fields);
        data.put("error", error);
        send(ex, status, "text/html", templates.render("index.html", data));
    }

    private void showResult(HttpExchange ex, String id) throws IOException {
        QuizResult result = results.get(id);
        if (result == null) {
            showForm(ex, steps.get(0), Map.of(), "That quiz is no longer on the board. Ask for a new one.", 404);
            return;
        }
        Map<String, Object> data = base(result.step());
        data.put("r", result);
        send(ex, 200, "text/html", templates.render("result.html", data));
    }

    private void showReport(HttpExchange ex, String id) throws IOException {
        QuizResult result = results.get(id);
        if (result == null) {
            send(ex, 404, "text/plain", "Unknown run");
            return;
        }
        send(ex, 200, "text/html", result.reportHtml());
    }

    /** What every page needs: the list of steps for the navigation, and the current step. */
    private Map<String, Object> base(StepInfo current) {
        Map<String, Object> data = new HashMap<>();
        data.put("steps", steps.stream().map(QuizStep::info).toList());
        data.put("current", current);
        return data;
    }

    private static Map<String, String> parseForm(InputStream body) throws IOException {
        String text = new String(body.readAllBytes(), StandardCharsets.UTF_8);
        Map<String, String> values = new HashMap<>();
        for (String pair : text.split("&")) {
            int eq = pair.indexOf('=');
            if (eq > 0) {
                values.put(URLDecoder.decode(pair.substring(0, eq), StandardCharsets.UTF_8),
                        URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8));
            }
        }
        return values;
    }

    private static void sendResource(HttpExchange ex, String resource, String type) throws IOException {
        try (InputStream in = QuizServer.class.getResourceAsStream(resource)) {
            if (in == null) {
                send(ex, 404, "text/plain", "Not found");
                return;
            }
            send(ex, 200, type, new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
    }

    private static void send(HttpExchange ex, int status, String type, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", type + "; charset=utf-8");
        ex.sendResponseHeaders(status, bytes.length);
        ex.getResponseBody().write(bytes);
    }
}
