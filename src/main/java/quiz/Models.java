package quiz;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;

/** One chat model for every agent. Set OPENAI_API_KEY; QUIZ_MODEL overrides the model name. */
public final class Models {

    private Models() {
    }

    public static ChatModel base() {
        return OpenAiChatModel.builder()
                .apiKey(System.getenv("OPENAI_API_KEY"))
                .modelName(System.getenv().getOrDefault("QUIZ_MODEL", "gpt-4.1-mini"))
                .temperature(0.7)
                .build();
    }
}
