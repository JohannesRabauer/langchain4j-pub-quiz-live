package quiz;

import dev.langchain4j.model.output.structured.Description;

import java.util.List;

/** One multiple-choice question. The model fills it in as structured output. */
@Description("One multiple-choice pub quiz question with four options")
public record McQuestion(
        @Description("The question text") String question,
        @Description("Exactly four answer options, without letters in front") List<String> options,
        @Description("The letter of the one correct option: A, B, C or D") String correct,
        @Description("One short, fun sentence that explains the right answer") String explanation) {
}
