package quiz;

import io.quarkus.qute.RawString;

import java.util.Arrays;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Turns the plain text a model returns into safe HTML: escaped, **bold**, paragraphs and line breaks. */
public final class Text {

    private static final Pattern BOLD = Pattern.compile("\\*\\*(.+?)\\*\\*");

    private Text() {
    }

    public static RawString html(String text) {
        String escaped = text.strip()
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
        String bold = BOLD.matcher(escaped).replaceAll("<strong>$1</strong>");
        String html = Arrays.stream(bold.split("\\R\\s*\\R"))
                .map(paragraph -> "<p>" + paragraph.strip().replaceAll("\\R", "<br>") + "</p>")
                .collect(Collectors.joining("\n"));
        return new RawString(html);
    }
}
