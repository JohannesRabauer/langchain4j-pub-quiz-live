package quiz;

import java.util.List;

/** One input of a step's form. The page builds the form from these, so a new step needs no new template. */
public record Field(String name, String label, String type, String value, String help, List<String> options) {

    public static Field text(String name, String label, String value, String help) {
        return new Field(name, label, "text", value, help, List.of());
    }

    public static Field number(String name, String label, String value, String help) {
        return new Field(name, label, "number", value, help, List.of());
    }

    public static Field select(String name, String label, String value, String help, String... options) {
        return new Field(name, label, "select", value, help, List.of(options));
    }

    public Field withValue(String newValue) {
        return new Field(name, label, type, newValue, help, options);
    }

    public boolean isSelect() {
        return type.equals("select");
    }

    public boolean isText() {
        return type.equals("text");
    }

    public boolean isNumber() {
        return type.equals("number");
    }
}
