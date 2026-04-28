package loganalyser.formatter;

public class OutputFormatterFactory {

    private OutputFormatterFactory() {
    }

    public static OutputFormatter create(String format) {
        return switch (format.toLowerCase()) {
            case "json" -> new JsonOutputFormatter();
            case "markdown" -> new MarkdownOutputFormatter();
            case "adoc" -> new AdocOutputFormatter();
            default -> throw new IllegalArgumentException("Неподдерживаемый формат: " + format);
        };
    }
}
