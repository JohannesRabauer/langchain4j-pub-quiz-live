package quiz;

import java.util.List;
import java.util.stream.Collectors;

/** Readable text for the timeline: quiz objects as lines instead of record dumps. */
final class Pretty {

    private Pretty() {
    }

    static String of(Object value) {
        if (value instanceof Quiz quiz) {
            return quiz.title() + "\n" + of(quiz.questions());
        }
        if (value instanceof McQuestion q) {
            String options = java.util.stream.IntStream.range(0, q.options().size())
                    .mapToObj(i -> (char) ('A' + i) + ") " + q.options().get(i))
                    .collect(Collectors.joining("  "));
            return q.question() + "\n" + options + "\nAnswer: " + q.correct();
        }
        if (value instanceof List<?> list) {
            return list.stream().map(Pretty::of).collect(Collectors.joining("\n\n"));
        }
        return String.valueOf(value);
    }
}
