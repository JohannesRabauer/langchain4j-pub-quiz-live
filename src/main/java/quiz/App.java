package quiz;

import dev.langchain4j.model.chat.ChatModel;

import java.util.List;

/** Starts the pub quiz master on http://127.0.0.1:8080 (change the port with PORT). */
public final class App {

    private App() {
    }

    public static void main(String[] args) throws Exception {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        ChatModel model = Models.openAi();
        QuizServer server = new QuizServer(List.of(
                new Step1Sequence(model),
                new Step2ParallelMapper(model),
                new Step3Loop(model),
                new Step4Supervisor(model),
                new Step5GoalOriented(model),
                new Step6DifficultyRamp(model)));
        int actual = server.start(port);
        System.out.println("Pub Quiz Master is open: http://127.0.0.1:" + actual);
    }
}
