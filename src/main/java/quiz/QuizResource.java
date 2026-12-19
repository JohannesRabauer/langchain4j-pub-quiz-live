package quiz;

import io.quarkus.qute.CheckedTemplate;
import io.quarkus.qute.TemplateInstance;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.MultivaluedMap;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The pages. A step page is a full page, running and polling swap only the run section with htmx. */
@Path("/")
@Produces(MediaType.TEXT_HTML)
public class QuizResource {

    @CheckedTemplate
    static class Templates {
        static native TemplateInstance index(List<StepInfo> steps, StepInfo current, List<Field> fields,
                                             RunView run, boolean hasKey, String model);

        static native TemplateInstance run(RunView run);
    }

    @Inject
    RunService runs;

    @ConfigProperty(name = "OPENAI_API_KEY", defaultValue = "")
    String apiKey;

    @ConfigProperty(name = "quarkus.langchain4j.openai.chat-model.model-name")
    String model;

    @GET
    public TemplateInstance home() {
        return page(runs.steps().get(0), null);
    }

    @GET
    @Path("steps/{id}")
    public TemplateInstance step(@PathParam("id") String id) {
        return page(find(id), null);
    }

    @POST
    @Path("steps/{id}/run")
    @Consumes(MediaType.APPLICATION_FORM_URLENCODED)
    public TemplateInstance start(@PathParam("id") String id, MultivaluedMap<String, String> form) {
        QuizStep step = find(id);
        Map<String, String> params = new HashMap<>();
        form.forEach((name, values) -> params.put(name, values.isEmpty() ? "" : values.get(0)));
        return Templates.run(RunView.of(runs.start(step, params)));
    }

    @GET
    @Path("runs/{id}")
    public TemplateInstance poll(@PathParam("id") String id) {
        return Templates.run(RunView.of(runs.find(id).orElseThrow(NotFoundException::new)));
    }

    private TemplateInstance page(QuizStep step, RunView run) {
        List<StepInfo> infos = runs.steps().stream().map(QuizStep::info).toList();
        return Templates.index(infos, step.info(), step.fields(), run, !apiKey.isBlank(), model);
    }

    private QuizStep find(String id) {
        return runs.step(id).orElseThrow(NotFoundException::new);
    }
}
