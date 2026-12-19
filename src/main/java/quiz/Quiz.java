package quiz;

import dev.langchain4j.model.output.structured.Description;

import java.util.List;

/** A whole quiz round, the result every step ends with. */
@Description("A pub quiz round")
public record Quiz(
        @Description("A catchy title for the round") String title,
        @Description("Two sentences in which the host welcomes the teams to this round") String intro,
        @Description("The questions of the round") List<McQuestion> questions) {
}
