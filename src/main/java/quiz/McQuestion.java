package quiz;

import dev.langchain4j.model.output.structured.Description;

import java.util.List;

/** One multiple-choice question. */
@Description("A multiple-choice pub quiz question")
public record McQuestion(
        @Description("The question text") String question,
        @Description("Exactly four answer options, without a letter in front") List<String> options,
        @Description("The letter of the correct option: A, B, C or D") String correct,
        @Description("One sentence that explains why the answer is correct") String explanation) {

    /** Index 0 to 3 of the correct option, or -1 if the letter is not usable. */
    public int correctIndex() {
        if (correct == null || correct.isBlank()) {
            return -1;
        }
        int index = Character.toUpperCase(correct.strip().charAt(0)) - 'A';
        return index >= 0 && index < options.size() ? index : -1;
    }
}
