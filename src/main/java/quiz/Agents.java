package quiz;

import dev.langchain4j.agentic.Agent;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;

import java.util.List;

/** The quiz agents. Each one is a single model call with one job. Method names are unique on purpose. */
public final class Agents {

    private Agents() {
    }

    public interface ThemePicker {
        @UserMessage("""
                Pick a fun pub quiz theme for this request: {{request}}
                Return only the theme, two to four words.
                """)
        @Agent(description = "Picks a pub quiz theme for a request", outputKey = "theme")
        String pick(@V("request") String request);
    }

    public interface QuizWriter {
        @UserMessage("""
                Write a pub quiz round about {{theme}} with exactly 5 multiple-choice questions.
                Difficulty: {{difficulty}}.
                Every question has exactly four options. Exactly one is correct, the other three are plausible
                but clearly wrong. Spread the correct letters over A, B, C and D. Give a one sentence explanation.
                """)
        @Agent(description = "Writes a pub quiz round with five multiple-choice questions for a theme", outputKey = "quiz")
        Quiz writeQuiz(@V("theme") String theme, @V("difficulty") String difficulty);
    }

    public interface QuizChecker {
        @UserMessage("""
                You are a strict fact checker. Check every question of this quiz: is the marked option really
                correct, and are the other three really wrong? Give one score from 0.0 to 1.0 for the whole quiz.
                Only give 1.0 if every question is definitely right and has exactly one correct option.
                Return only the score and nothing else.

                {{quiz}}
                """)
        @Agent(value = "Scores a quiz for factual correctness", outputKey = "score")
        double check(@V("quiz") Quiz quiz);
    }

    // Step 3: rewrite what the checker doubts.

    public interface QuizFixer {
        @UserMessage("""
                The fact checker scored this quiz {{score}} out of 1.0. Rewrite every question whose marked answer
                is wrong, doubtful or not the only correct option. Keep the topic, the title, the intro and the
                questions that are fine. Return the complete quiz with all its questions.

                {{quiz}}
                """)
        @Agent(description = "Rewrites doubtful questions of a quiz and returns the whole quiz", outputKey = "quiz")
        Quiz fix(@V("quiz") Quiz quiz, @V("score") double score);
    }

    // Step 5: takes the score as an input, so the planner has to call the checker first.

    public interface QuizFinisher {
        @UserMessage("""
                The fact checker scored this quiz {{score}} out of 1.0. If the score is below 0.8, rewrite
                the doubtful questions. Otherwise return the quiz unchanged. Return the complete quiz.

                {{quiz}}
                """)
        @Agent(description = "Returns the final quiz, with doubtful questions rewritten", outputKey = "finalQuiz")
        Quiz finish(@V("quiz") Quiz quiz, @V("score") double score);
    }

    // Step 2: one question per category, and the host's welcome.

    public interface CategoryQuestionWriter {
        @UserMessage("""
                Write one multiple-choice pub quiz question in the category {{category}}.
                The question has exactly four options. Exactly one is correct, the other three are plausible
                but clearly wrong. Give the letter of the correct one and a one sentence explanation.
                """)
        @Agent(description = "Writes one multiple-choice question for a category", outputKey = "question")
        McQuestion writeCategoryQuestion(@V("category") String category);
    }

    public interface RoundIntro {
        @UserMessage("""
                You are the host of a pub quiz. Write two sentences that welcome the teams to a round
                with these questions. Do not give away any answer.

                {{questions}}
                """)
        @Agent(description = "Writes the host's welcome for a list of questions", outputKey = "intro")
        String writeIntro(@V("questions") List<McQuestion> questions);
    }

    // Step 4: a writer with a free number of questions, for the supervisor.

    public interface RoundWriter {
        /**
         * Takes the request itself and reads the number of questions from it. A supervisor can only pass what is
         * in the shared scope, and a separate "count" input is never there: the run fails with MissingArgumentException.
         */
        @UserMessage("""
                Write a pub quiz round about {{theme}} with multiple-choice questions.
                The original request was: {{request}}
                Use the number of questions that the request asks for, and exactly 5 if it names none.
                Every question has exactly four options. Exactly one is correct, the other three are plausible
                but clearly wrong. Spread the correct letters over A, B, C and D. Give a one sentence explanation.
                """)
        @Agent(description = "Writes a pub quiz round for a theme, with as many multiple-choice questions as the request asks for",
                outputKey = "quiz")
        Quiz writeRound(@V("theme") String theme, @V("request") String request);
    }

    // Step 6: single questions at a difficulty level.

    /** The writer of step 6. Its single input carries the theme and the level, see the planner. */
    public interface LevelQuestionWriter {
        @UserMessage("""
                Write one multiple-choice pub quiz question. {{level}}
                The question has exactly four options. Exactly one is correct, the other three are plausible
                but clearly wrong. Give the letter of the correct one and a one sentence explanation.
                """)
        @Agent(description = "Writes one multiple-choice question for a theme at a difficulty level",
                outputKey = "question")
        McQuestion writeLevelQuestion(@V("level") String level);
    }

    public interface QuestionChecker {
        @UserMessage("""
                You are a strict fact checker. Is the marked option of this question really correct, and are the
                other three really wrong? Give a score from 0.0 to 1.0. Only give 1.0 if it is definitely right.
                Return only the score and nothing else.

                {{question}}
                """)
        @Agent(description = "Scores one quiz question for factual correctness", outputKey = "score")
        double checkQuestion(@V("question") McQuestion question);
    }

    /** Mapper shells: the mapper runs its one subagent once per item. */
    public interface WriteAll {
        @Agent("Writes one question per difficulty level, all at the same time")
        List<McQuestion> writeAll(@V("levels") List<String> levels);
    }

    public interface CheckAll {
        @Agent("Fact-checks a list of questions, all at the same time")
        List<Double> checkAll(@V("questions") List<McQuestion> questions);
    }

    public interface CategoryRound {
        @Agent("Writes one question per category, all at the same time")
        List<McQuestion> write(@V("categories") List<String> categories);
    }
}
