package loganalyser;

import loganalyser.cli.CliArgs;
import loganalyser.cli.CliValidator;
import loganalyser.formatter.OutputFormatter;
import loganalyser.formatter.OutputFormatterFactory;
import loganalyser.io.ReportWriter;
import loganalyser.model.LogEntry;
import loganalyser.model.LogStatistics;
import loganalyser.parser.LogFileResolver;
import loganalyser.parser.NginxLogParser;
import loganalyser.stats.StatisticsCollector;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.logging.ConsoleHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;
import java.util.stream.Collectors;

public class Main {
    private static final Logger LOGGER = Logger.getLogger(Main.class.getName());

    public static void main(String[] args) {
        configureLogging();

        try {
            run(args);
            System.exit(0);
        } catch (IllegalArgumentException e) {
            LOGGER.severe("Ошибка входных параметров: " + e.getMessage());
            System.exit(2);
        } catch (Exception e) {
            LOGGER.severe("Непредвиденная ошибка: " + e.getMessage());
            System.exit(1);
        }
    }

    static void run(String[] args) throws IOException {
        if (isHelpRequested(args)) {
            printUsage();
            return;
        }

        LOGGER.info("Разбор аргументов командной строки...");
        CliArgs cliArgs = CliArgs.parse(args);

        LOGGER.info("Валидация параметров...");
        CliValidator.validate(cliArgs);

        LOGGER.info("Поиск лог-файлов...");
        LogFileResolver fileResolver = new LogFileResolver();
        List<Path> logFiles = fileResolver.resolve(cliArgs.paths());
        LOGGER.info("Найдено файлов: " + logFiles.size());

        List<String> fileNames = logFiles.stream()
            .map(p -> p.getFileName().toString())
            .collect(Collectors.toList());

        LOGGER.info("Обработка лог-файлов...");
        NginxLogParser parser = new NginxLogParser();
        StatisticsCollector collector = new StatisticsCollector();

        LocalDate from = cliArgs.from();
        LocalDate to = cliArgs.to();

        for (Path logFile : logFiles) {
            LOGGER.info("Обработка файла: " + logFile);
            processFile(logFile, parser, collector, from, to);
        }

        LOGGER.info("Формирование статистики...");
        LogStatistics statistics = collector.build(fileNames);

        LOGGER.info("Форматирование результата в формате: " + cliArgs.format());
        OutputFormatter formatter = OutputFormatterFactory.create(cliArgs.format());
        String result = formatter.format(statistics);

        ReportWriter.write(result, cliArgs.output());

        LOGGER.info("Анализ завершён успешно.");
    }

    private static boolean isHelpRequested(String[] args) {
        if (args == null) {
            return false;
        }
        for (String arg : args) {
            if ("--help".equals(arg) || "-h".equals(arg)) {
                return true;
            }
        }
        return false;
    }

    static void processFile(Path logFile, NginxLogParser parser,
                                    StatisticsCollector collector,
                                    LocalDate from, LocalDate to) throws IOException {
        try (BufferedReader reader = Files.newBufferedReader(logFile)) {
            String line;
            long lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                Optional<LogEntry> entry = parser.parse(line);
                if (entry.isEmpty()) {
                    continue;
                }

                LogEntry logEntry = entry.get();

                if (!isInDateRange(logEntry.timeLocal(), from, to)) {
                    continue;
                }

                collector.accept(logEntry);
            }
            LOGGER.info("Обработано строк в файле " + logFile.getFileName() + ": " + lineNumber);
        }
    }

    static boolean isInDateRange(OffsetDateTime dateTime, LocalDate from, LocalDate to) {
        LocalDate entryDate = dateTime.toLocalDate();

        if (from != null && entryDate.isBefore(from)) {
            return false;
        }
        return to == null || !entryDate.isAfter(to);
    }

    private static void configureLogging() {
        Logger rootLogger = Logger.getLogger("");
        for (var handler : rootLogger.getHandlers()) {
            rootLogger.removeHandler(handler);
        }

        ConsoleHandler consoleHandler = new ConsoleHandler() {
            @Override
            protected void setOutputStream(java.io.OutputStream out) throws SecurityException {
                super.setOutputStream(System.out);
            }
        };
        consoleHandler.setLevel(Level.ALL);
        consoleHandler.setFormatter(new SimpleFormatter());
        rootLogger.addHandler(consoleHandler);
        rootLogger.setLevel(Level.INFO);
    }

    private static void printUsage() {
        String usage = """
            Доступные параметры:
              --path, -p     Путь(и) к входным логам (.log/.txt), можно glob
              --format, -f   Формат результата: json | markdown | adoc
              --output, -o   Путь к выходному файлу
              --from         Дата начала (ISO8601, yyyy-MM-dd), включительно
              --to           Дата окончания (ISO8601, yyyy-MM-dd), включительно
              --help, -h     Показать эту справку

            Примеры:
              java -cp /tmp/loganalyser-classes loganalyser.Main \\
                --path logs/testcases/access_ok.log --format json --output /tmp/report.json

              java -cp /tmp/loganalyser-classes loganalyser.Main \\
                --path 'logs/testcases/access_glob_*.log' --format markdown --output /tmp/report.md

              java -cp /tmp/loganalyser-classes loganalyser.Main \\
                --path logs/testcases/access_ok.log --format adoc --output /tmp/report.ad \\
                --from 2015-05-17 --to 2015-05-18
            """;
        System.out.println(usage);
    }
}


