package loganalyser.cli;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

public class CliValidator {
    private static final Set<String> SUPPORTED_FORMATS = Set.of("json", "markdown", "adoc");

    private CliValidator() {
    }

    public static void validate(CliArgs args) {
        validatePaths(args.paths());
        validateFormat(args.format());
        validateOutput(args.output(), args.format());
        validateDates(args.from(), args.to());
    }

    private static void validatePaths(List<String> paths) {
        if (paths == null || paths.isEmpty()) {
            throw new IllegalArgumentException(
                    "Необходимо указать хотя бы один путь к лог-файлу (--path)");
        }
    }

    private static void validateFormat(String format) {
        if (format == null || format.isBlank()) {
            throw new IllegalArgumentException(
                    "Необходимо указать формат вывода (--format)");
        }
        if (!SUPPORTED_FORMATS.contains(format.toLowerCase())) {
            throw new IllegalArgumentException(
                    "Неподдерживаемый формат вывода: " + format
                            + ". Поддерживаемые форматы: " + SUPPORTED_FORMATS);
        }
    }

    private static void validateOutput(String output, String format) {
        if (output == null || output.isBlank()) {
            throw new IllegalArgumentException(
                    "Необходимо указать путь к файлу результата (--output)");
        }

        Path outputPath = Path.of(output);
        if (Files.exists(outputPath)) {
            throw new IllegalArgumentException(
                    "Файл по указанному пути уже существует: " + output);
        }

        Path parent = outputPath.getParent();
        Path targetDir = parent != null ? parent : Path.of(".");
        if (!Files.isDirectory(targetDir)) {
            throw new IllegalArgumentException(
                    "Директория недоступна для записи: " + targetDir);
        }

        try {
            Path tempFile = Files.createTempFile(targetDir, ".loganalyser_check", ".tmp");
            Files.delete(tempFile);
        } catch (IOException e) {
            throw new IllegalArgumentException(
                    "Директория недоступна для записи: " + targetDir);
        }

        String expectedExtension = getExpectedExtension(format);
        if (expectedExtension != null
                && !output.toLowerCase().endsWith(expectedExtension)) {
            throw new IllegalArgumentException(
                    "Расширение файла не соответствует формату '" + format
                            + "'. Ожидаемое расширение: " + expectedExtension);
        }
    }

    private static String getExpectedExtension(String format) {
        if (format == null) return null;
        return switch (format.toLowerCase()) {
            case "markdown" -> ".md";
            case "json" -> ".json";
            case "adoc" -> ".ad";
            default -> null;
        };
    }

    private static void validateDates(java.time.LocalDate from, java.time.LocalDate to) {
        if (from != null && to != null && !from.isBefore(to)) {
            throw new IllegalArgumentException(
                    "Дата --from (" + from + ") должна быть раньше даты --to (" + to + ")");
        }
    }
}
