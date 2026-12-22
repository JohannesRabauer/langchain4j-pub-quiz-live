package quiz;

import dev.langchain4j.agentic.Agent;
import dev.langchain4j.agentic.scope.ResultWithAgenticScope;
import dev.langchain4j.service.V;

/** The whole system as one typed call. The scope comes with the result, so we can read what every agent left. */
public interface QuizMaster {

    @Agent("Makes a pub quiz: picks a theme, writes the questions and fact-checks them")
    ResultWithAgenticScope<Quiz> makeQuiz(@V("request") String request, @V("difficulty") String difficulty);
}
