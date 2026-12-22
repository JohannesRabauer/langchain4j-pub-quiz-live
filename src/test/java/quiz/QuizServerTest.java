package quiz;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Page tests with stub steps. No model is called. */
class QuizServerTest {

    private static final StepInfo FIRST = new StepInfo("sequence", 1, "Sequence", "sequenceBuilder()",
            "Your code decides", "Three agents in a row.", "The order never changes.");
    private static final StepInfo SECOND = new StepInfo("planner", 2, "Our own Planner", "Planner",
            "Our code decides", "A ramp.", "Only one question is rewritten.");

    /** A step that makes no model call. The request "boom" fails like a model that is down. */
    private record StubStep(StepInfo info, List<Field> fields, Double score, List<String> notes) implements QuizStep {

        @Override
        public QuizResult run(Map<String, String> params) {
            if ("boom".equals(params.get("request"))) {
                throw new IllegalStateException("model unavailable");
            }
            if (params.containsKey("passMark")) {
                Double.parseDouble(params.get("passMark"));
            }
            return new QuizResult("run-" + info.id(), info, Map.of("request", params.getOrDefault("request", "")),
                    "Pop Classics", sampleQuiz(), score, 4200, notes, "<html><body>monitor report</body></html>");
        }
    }

    static Quiz sampleQuiz() {
        return new Quiz("Tunes & <Tales>", "Welcome, teams!", List.of(
                new McQuestion("Who sang <b>Thriller</b>?", List.of("Prince", "Michael Jackson", "Madonna", "Cher"),
                        "B", "Michael Jackson released it in 1982."),
                new McQuestion("Which band wrote Yellow?", List.of("Coldplay", "U2", "Muse", "Oasis"),
                        "A", "Coldplay released it in 2000.")));
    }

    private static QuizServer server;
    private static String base;
    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NEVER).build();

    @BeforeAll
    static void start() throws Exception {
        server = new QuizServer(List.of(
                // Listed in the wrong order on purpose, the server sorts by number.
                new StubStep(SECOND, List.of(
                        Field.text("request", "Theme", "video games", "A theme."),
                        Field.number("passMark", "Pass mark", "0.8", "Try 1.01.")), null,
                        List.of("Question 3 scored 0.20. Rewriting only that one (repair 1 of 3).")),
                new StubStep(FIRST, List.of(
                        Field.text("request", "What kind of quiz?", "a music quiz", "Any request."),
                        Field.select("difficulty", "Difficulty", "medium", "", "easy", "medium", "hard")), 0.9,
                        List.of())));
        base = "http://127.0.0.1:" + server.start(0);
    }

    @AfterAll
    static void stop() {
        server.stop();
    }

    private static HttpResponse<String> get(String path) throws Exception {
        return CLIENT.send(HttpRequest.newBuilder(URI.create(base + path)).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private static HttpResponse<String> post(String path, String body) throws Exception {
        return CLIENT.send(HttpRequest.newBuilder(URI.create(base + path))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void homeShowsTheFirstStepAndTheNavigation() throws Exception {
        var response = get("/");
        assertEquals(200, response.statusCode());
        String page = response.body();
        assertTrue(page.contains("Ring the bell and run it"));
        assertTrue(page.contains("<option value=\"medium\" selected>"));
        assertTrue(page.contains("href=\"/steps/sequence\""));
        assertTrue(page.contains("href=\"/steps/planner\""));
        assertTrue(page.indexOf("/steps/sequence") < page.indexOf("/steps/planner"));
    }

    @Test
    void everyStepHasItsOwnFormBuiltFromItsFields() throws Exception {
        String page = get("/steps/planner").body();
        assertTrue(page.contains("Our own Planner"));
        assertTrue(page.contains("name=\"passMark\" type=\"number\""));
        assertTrue(page.contains("value=\"0.8\""));
        assertTrue(page.contains("action=\"/steps/planner\""));
        assertEquals(404, get("/steps/nope").statusCode());
    }

    @Test
    void runRedirectsToTheResultWithQuestionsAnswersAndReport() throws Exception {
        var redirect = post("/steps/sequence", "request=a+music+quiz&difficulty=medium");
        assertEquals(303, redirect.statusCode());
        assertEquals("/quiz/run-sequence", redirect.headers().firstValue("Location").orElseThrow());

        String page = get("/quiz/run-sequence").body();
        assertTrue(page.contains("Pop Classics"));
        assertTrue(page.contains("Welcome, teams!"));
        assertTrue(page.contains("Michael Jackson"));
        assertTrue(page.contains("Answer B."));
        assertTrue(page.contains("option correct"));
        assertTrue(page.contains("Fact check 90 %"));
        assertTrue(page.contains("src=\"/report/run-sequence\""));
        assertFalse(page.contains("What was decided on the way"));

        assertEquals("<html><body>monitor report</body></html>", get("/report/run-sequence").body());
    }

    @Test
    void resultWithoutScoreShowsNotesAndNoFactCheckChip() throws Exception {
        post("/steps/planner", "request=video+games&passMark=1.01");
        String page = get("/quiz/run-planner").body();
        assertTrue(page.contains("Not fact-checked"));
        assertFalse(page.contains("Fact check "));
        assertTrue(page.contains("What was decided on the way"));
        assertTrue(page.contains("Rewriting only that one"));
        assertTrue(page.contains("Our own Planner"));
    }

    @Test
    void modelTextIsEscaped() throws Exception {
        post("/steps/sequence", "request=x");
        String page = get("/quiz/run-sequence").body();
        assertFalse(page.contains("<b>Thriller</b>"));
        assertTrue(page.contains("&lt;b&gt;Thriller&lt;/b&gt;"));
        assertTrue(page.contains("Tunes &amp; &lt;Tales&gt;"));
    }

    @Test
    void failingStepShowsAnErrorOnItsFormAndKeepsTheInput() throws Exception {
        var response = post("/steps/sequence", "request=boom&difficulty=hard");
        assertEquals(502, response.statusCode());
        assertTrue(response.body().contains("model unavailable"));
        assertTrue(response.body().contains("value=\"boom\""));
        assertTrue(response.body().contains("<option value=\"hard\" selected>"));
    }

    @Test
    void notANumberIsABadRequest() throws Exception {
        var response = post("/steps/planner", "request=video+games&passMark=lots");
        assertEquals(400, response.statusCode());
        assertTrue(response.body().contains("value=\"lots\""));
    }

    @Test
    void emptyTextFieldIsRejected() throws Exception {
        var response = post("/steps/sequence", "request=+&difficulty=easy");
        assertEquals(400, response.statusCode());
        assertTrue(response.body().contains("Please fill in: What kind of quiz?"));
    }

    @Test
    void unknownRunsAndPathsAreNotFound() throws Exception {
        assertEquals(404, get("/quiz/nope").statusCode());
        assertEquals(404, get("/report/nope").statusCode());
        assertEquals(404, get("/elsewhere").statusCode());
    }

    @Test
    void stylesheetIsServed() throws Exception {
        var response = get("/css/quiz.css");
        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("--amber"));
    }
}
