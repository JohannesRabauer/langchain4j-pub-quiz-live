package quiz;

import io.quarkus.qute.TemplateData;

/**
 * What the page shows about a step. {@code decider} says who picks the next agent,
 * {@code watch} is the thing to look at in the timeline while it runs.
 */
@TemplateData
public record StepInfo(String id, int number, String title, String api, String decider, String summary, String watch) {
}
