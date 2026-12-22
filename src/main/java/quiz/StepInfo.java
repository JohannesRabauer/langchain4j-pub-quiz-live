package quiz;

/**
 * What the page says about one step.
 *
 * @param api  the LangChain4j API the step is about
 * @param who  who decides which agent runs next
 * @param hint what to look at in the result
 */
public record StepInfo(String id, int number, String title, String api, String who, String description, String hint) {
}
