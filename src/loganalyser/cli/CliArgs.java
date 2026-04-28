package loganalyser.cli;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class CliArgs {

    private final List<String> paths = new ArrayList<>();
    private String format;
    private String output;
    private LocalDate from;
    private LocalDate to;

    private CliArgs() {
    }

    public static CliArgs parse(String[] args) {
        CliArgs cliArgs = new CliArgs();

        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--path", "-p" -> {
                    i++;
                    if (i >= args.length || args[i].startsWith("-")) {
                        throw new IllegalArgumentException("Не указано значение для параметра --path");
                    }
                    while (i < args.length && !args[i].startsWith("-")) {
                        cliArgs.paths.add(args[i]);
                        i++;
                    }
                    i--;
                }
                case "--format", "-f" -> {
                    i++;
                    if (i < args.length && !args[i].startsWith("-")) {
                        cliArgs.format = args[i];
                    } else {
                        throw new IllegalArgumentException("Не указано значение для параметра --format");
                    }
                }
                case "--output", "-o" -> {
                    i++;
                    if (i < args.length && !args[i].startsWith("-")) {
                        cliArgs.output = args[i];
                    } else {
                        throw new IllegalArgumentException("Не указано значение для параметра --output");
                    }
                }
                case "--from" -> {
                    i++;
                    if (i < args.length && !args[i].startsWith("-")) {
                        try {
                            cliArgs.from = LocalDate.parse(args[i]);
                        } catch (DateTimeParseException e) {
                            throw new IllegalArgumentException(
                                    "Некорректный формат даты --from: " + args[i]
                                            + ". Ожидается ISO8601 (yyyy-MM-dd)");
                        }
                    } else {
                        throw new IllegalArgumentException("Не указано значение для параметра --from");
                    }
                }
                case "--to" -> {
                    i++;
                    if (i < args.length && !args[i].startsWith("-")) {
                        try {
                            cliArgs.to = LocalDate.parse(args[i]);
                        } catch (DateTimeParseException e) {
                            throw new IllegalArgumentException(
                                    "Некорректный формат даты --to: " + args[i]
                                            + ". Ожидается ISO8601 (yyyy-MM-dd)");
                        }
                    } else {
                        throw new IllegalArgumentException("Не указано значение для параметра --to");
                    }
                }
                default -> throw new IllegalArgumentException("Неизвестный параметр: " + args[i]);
            }
        }
        return cliArgs;
    }

    public List<String> paths() {
        return paths;
    }

    public String format() {
        return format;
    }

    public String output() {
        return output;
    }

    public LocalDate from() {
        return from;
    }

    public LocalDate to() {
        return to;
    }
}
