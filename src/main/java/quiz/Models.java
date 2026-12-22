package quiz;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.Capability;
import dev.langchain4j.model.openai.OpenAiChatModel;

import java.time.Duration;
import java.util.Set;

/** The chat model. The key comes from the environment, never from a file. */
public final class Models {

    private Models() {
    }

    public static ChatModel openAi() {
        String key = System.getenv("OPENAI_API_KEY");
        if (key == null || key.isBlank()) {
            throw new IllegalStateException("Set OPENAI_API_KEY in the environment before you start the app.");
        }
        String name = System.getenv().getOrDefault("QUIZ_MODEL", "gpt-4.1-mini");
        return OpenAiChatModel.builder()
                .apiKey(key)
                .modelName(name)
                .temperature(0.7)
                .timeout(Duration.ofSeconds(60))
                // Needed so that agents can return a typed Quiz.
                .supportedCapabilities(Set.of(Capability.RESPONSE_FORMAT_JSON_SCHEMA))
                .strictJsonSchema(true)
                .build();
    }
}
