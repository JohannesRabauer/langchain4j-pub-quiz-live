package quiz;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * What one run leaves behind: the quiz, what the agents decided on the way, and the monitor's HTML report.
 *
 * @param inputs the submitted form, label to value
 * @param score  fact-checker score from 0.0 to 1.0, a model's opinion and not a proof. Null without a checker.
 * @param notes  lines about decisions, for example which agents a supervisor picked
 */
public record QuizResult(String id, StepInfo step, Map<String, String> inputs, String theme, Quiz quiz, Double score,
                         long millis, List<String> notes, String reportHtml) {

    public record OptionView(String letter, String text, boolean correct) {
    }

    public record QuestionView(int number, String text, List<OptionView> options, String correctLetter,
                               String explanation) {
    }

    /** The questions prepared for the template: lettered options with the correct one marked. */
    public List<QuestionView> questions() {
        List<QuestionView> views = new ArrayList<>();
        int number = 1;
        for (McQuestion question : quiz.questions()) {
            List<OptionView> options = new ArrayList<>();
            int correct = question.correctIndex();
            for (int i = 0; i < question.options().size(); i++) {
                options.add(new OptionView(String.valueOf((char) ('A' + i)), question.options().get(i), i == correct));
            }
            String letter = correct >= 0 ? String.valueOf((char) ('A' + correct)) : "?";
            views.add(new QuestionView(number++, question.question(), options, letter, question.explanation()));
        }
        return views;
    }

    public boolean hasScore() {
        return score != null;
    }

    public boolean hasNotes() {
        return !notes.isEmpty();
    }

    public boolean hasTheme() {
        return theme != null && !theme.isBlank();
    }

    public String scorePercent() {
        return hasScore() ? Math.round(score * 100) + " %" : "";
    }

    public String seconds() {
        return String.format(Locale.ROOT, "%.1f s", millis / 1000.0);
    }
}
