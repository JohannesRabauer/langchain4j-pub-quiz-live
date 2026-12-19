package quiz;

import io.quarkus.qute.TemplateData;

import java.util.List;

/** One input of a step form. {@code type} is "text", "number" or "select". */
@TemplateData
public record Field(String name, String label, String type, String value, String hint, List<String> options) {

    public static Field text(String name, String label, String value, String hint) {
        return new Field(name, label, "text", value, hint, List.of());
    }

    public static Field number(String name, String label, String value, String hint) {
        return new Field(name, label, "number", value, hint, List.of());
    }

    public static Field select(String name, String label, String value, String hint, String... options) {
        return new Field(name, label, "select", value, hint, List.of(options));
    }

    public boolean isText() {
        return "text".equals(type);
    }

    public boolean isNumber() {
        return "number".equals(type);
    }

    public boolean isSelect() {
        return "select".equals(type);
    }
}
