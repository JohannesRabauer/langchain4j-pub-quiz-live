package quiz;

import dev.langchain4j.agentic.Agent;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;

import java.util.List;

/** The quiz agents. Each one is a single model call with one job. */
public final class Agents {

    private Agents() {
    }

    public interface ThemePicker {
        @UserMessage("""
                Pick a fun pub quiz theme for this request: {{request}}
                Return only the theme, two to four words.
                """)
        @Agent(value = "Picks a pub quiz theme for a request", outputKey = "theme")
        String pick(@V("request") String request);
    }

    public interface QuestionWriter {
        @UserMessage("""
                Write one pub quiz question about {{theme}}. Difficulty: {{difficulty}}.
                Put the question on the first line and the correct answer on a second line starting with "Answer:".
                Return only those two lines.
                """)
        @Agent(value = "Writes one pub quiz question with its answer", outputKey = "question")
        String writeQuestion(@V("theme") String theme, @V("difficulty") String difficulty);
    }

    public interface FactChecker {
        @UserMessage("""
                You are a strict fact checker. Check this pub quiz question and its answer.
                Give a score from 0.0 to 1.0. Only give 1.0 if the answer is definitely correct
                and the question has exactly one correct answer.
                Return only the score and nothing else.

                {{question}}
                """)
        @Agent(value = "Scores a quiz question for factual correctness", outputKey = "score")
        double check(@V("question") String question);
    }

    public interface QuestionFixer {
        @UserMessage("""
                This pub quiz question may have a wrong or ambiguous answer. Rewrite it so that the answer is
                definitely correct and unambiguous. Keep the topic. Keep the format: the question on the first
                line, then a line starting with "Answer:". Return only those two lines.

                {{question}}
                """)
        @Agent(value = "Rewrites a quiz question so its answer is correct and unambiguous", outputKey = "question")
        String fix(@V("question") String question);
    }

    public interface HostScript {
        @UserMessage("""
                You are the host of a pub quiz. Write a short script, three or four sentences,
                that introduces this question and reveals the answer after a pause.

                {{question}}
                """)
        @Agent(value = "Writes the host script for one quiz question", outputKey = "script")
        String writeScript(@V("question") String question);
    }

    /** Like HostScript, but it also sees the fact-check score and says so if the score is low. */
    public interface CheckedHostScript {
        @UserMessage("""
                You are the host of a pub quiz. Write a short script, three or four sentences,
                that introduces this question and reveals the answer after a pause.
                The fact checker scored the question {{score}} out of 1.0.
                If the score is below 0.8, the host admits the answer may be disputed.

                {{question}}
                """)
        @Agent(value = "Writes the host script for one checked quiz question", outputKey = "script")
        String writeCheckedScript(@V("question") String question, @V("score") double score);
    }

    public interface CategoryQuestionWriter {
        @UserMessage("""
                Write one pub quiz question in the category {{category}}.
                Put the question on the first line and the correct answer on a second line starting with "Answer:".
                Return only those two lines.
                """)
        @Agent(value = "Writes one quiz question for a category", outputKey = "question")
        String writeCategoryQuestion(@V("category") String category);
    }

    public interface RoundScript {
        @UserMessage("""
                You are the host of a pub quiz. Write the script for a whole round:
                a short welcome, then each question with a pause before its answer.

                {{questions}}
                """)
        @Agent(value = "Writes the host script for a list of quiz questions", outputKey = "script")
        String writeRoundScript(@V("questions") List<String> questions);
    }

    // The next three are for the supervisor. They work on a whole round as one text.

    public interface RoundWriter {
        @UserMessage("""
                Write a pub quiz round about {{theme}} with {{count}} questions.
                Number the questions. After each question put its answer on a line starting with "Answer:".
                Return only the round.
                """)
        @Agent(value = "Writes a numbered pub quiz round with answers for a theme and a number of questions",
                outputKey = "round")
        String writeRound(@V("theme") String theme, @V("count") int count);
    }

    public interface RoundChecker {
        @UserMessage("""
                You are a strict fact checker. Check every question and answer of this quiz round.
                If all are correct, answer "ALL OK". Otherwise list the numbers of the wrong or
                ambiguous questions and say why.

                {{round}}
                """)
        @Agent(value = "Fact-checks a quiz round and reports wrong or ambiguous questions", outputKey = "report")
        String check(@V("round") String round);
    }

    public interface RoundHostScript {
        @UserMessage("""
                You are the host of a pub quiz. Write the script for this round:
                a short welcome, then each question with a pause before its answer.

                {{round}}
                """)
        @Agent(value = "Writes the host script for a finished quiz round", outputKey = "script")
        String writeScriptForRound(@V("round") String round);
    }

    /** The writer of step 6. The level ("2 of 5: easy") comes from the scope, so one agent serves every level. */
    public interface LevelQuestionWriter {
        @UserMessage("""
                Write one pub quiz question. {{level}}
                Put the question on the first line and the correct answer on a second line starting with "Answer:".
                Return only those two lines.
                """)
        @Agent(value = "Writes one quiz question for a theme at a difficulty level", outputKey = "question")
        String writeLevelQuestion(@V("level") String level);
    }

    /** Step 6 writes all five questions at once, one per level. */
    public interface WriteAll {
        @Agent("Writes one question per difficulty level, all at the same time")
        List<String> writeAll(@V("levels") List<String> levels);
    }

    /** Step 6 scores all five questions at once. */
    public interface CheckAll {
        @Agent("Fact-checks a list of questions, all at the same time")
        List<Double> checkAll(@V("questions") List<String> questions);
    }
}
