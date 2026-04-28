package loganalyser;

import loganalyser.model.LogEntry;
import loganalyser.model.LogStatistics;
import loganalyser.parser.NginxLogParser;
import loganalyser.parser.LogFileResolver;
import loganalyser.stats.StatisticsCollector;
import loganalyser.stats.TDigest;
import loganalyser.formatter.AdocOutputFormatter;
import loganalyser.formatter.JsonOutputFormatter;
import loganalyser.formatter.MarkdownOutputFormatter;
import loganalyser.formatter.OutputFormatterFactory;
import loganalyser.formatter.OutputFormatter;
import loganalyser.cli.CliArgs;
import loganalyser.cli.CliValidator;
import loganalyser.io.ReportWriter;
import loganalyser.util.HttpStatusCodes;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public class TestRunner {
    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        System.out.println("=== Запуск тестов ===\n");

        System.out.println("--- NginxLogParser ---");
        testParseValidLine();
        testParseInvalidLine();
        testParseEmptyLine();
        testParseNullLine();
        testParseLineWithDash();
        testParseLineExtractsResourceWithoutMethod();

        System.out.println("\n--- StatisticsCollector ---");
        testStatisticsCollector();
        testStatisticsCollectorEmpty();
        testStatisticsCollectorStartEndDate();
        testStatisticsCollectorTop10Resources();
        testStatisticsCollectorDateDistributionPercentage();

        System.out.println("\n--- TDigest ---");
        testTDigestSimple();
        testTDigestP95();
        testTDigestLargeDataset();
        testTDigestSingleValue();
        testTDigestEmpty();
        testTDigestCount();

        System.out.println("\n--- Formatters ---");
        testJsonFormatter();
        testJsonFormatterSchema();
        testJsonFormatterPrecision();
        testMarkdownFormatter();
        testMarkdownFormatterTables();
        testAdocFormatter();
        testOutputFormatterFactory();
        testOutputFormatterFactoryInvalid();

        System.out.println("\n--- CliArgs ---");
        testCliArgsParsing();
        testCliArgsMinimal();
        testCliArgsMultiplePaths();
        testCliArgsShortFlags();
        testCliArgsInvalidDate();
        testCliArgsMissingPathValue();
        testCliArgsMissingFormatValue();
        testCliArgsUnknownParam();
        testCliArgsFormatNotSpecified();

        System.out.println("\n--- CliValidator ---");
        testValidatorNoPaths();
        testValidatorNoFormat();
        testValidatorNoOutput();
        testValidatorInvalidFormat();
        testValidatorAdocOutputExtension();
        testValidatorOutputExtensionMismatch();
        testValidatorDateFromAfterTo();
        testValidatorValidInput();

        System.out.println("\n--- LogFileResolver ---");
        testLogFileResolverExistingFile();
        testLogFileResolverGlob();
        testLogFileResolverGlobUnsupportedExtension();
        testLogFileResolverNotFound();

        System.out.println("\n--- HttpStatusCodes ---");
        testHttpStatusCodesKnown();
        testHttpStatusCodesUnknown();

        System.out.println("\n--- ReportWriter ---");
        testReportWriterToFile();

        System.out.println("\n--- Main.isInDateRange ---");
        testDateRangeWithin();
        testDateRangeBefore();
        testDateRangeAfter();
        testDateRangeNoFrom();
        testDateRangeNoTo();
        testDateRangeNoBounds();

        System.out.println("\n=== Результаты ===");
        System.out.println("Пройдено: " + passed);
        System.out.println("Провалено: " + failed);
        System.out.println("Всего: " + (passed + failed));

        if (failed > 0) {
            System.exit(1);
        }
    }


    private static void testParseValidLine() {
        NginxLogParser parser = new NginxLogParser();
        String line = "93.180.71.3 - - [17/May/2015:08:05:32 +0000] \"GET /downloads/product_1 HTTP/1.1\" 304 0 \"-\" \"Debian APT-HTTP/1.3 (0.8.16~exp12ubuntu10.21)\"";

        Optional<LogEntry> result = parser.parse(line);

        assertTest("parseValidLine - isPresent", result.isPresent());
        if (result.isPresent()) {
            LogEntry entry = result.get();
            assertTest("parseValidLine - remoteAddr", "93.180.71.3".equals(entry.remoteAddr()));
            assertTest("parseValidLine - remoteUser", "-".equals(entry.remoteUser()));
            assertTest("parseValidLine - method", "GET".equals(entry.method()));
            assertTest("parseValidLine - resource", "/downloads/product_1".equals(entry.resource()));
            assertTest("parseValidLine - protocol", "HTTP/1.1".equals(entry.protocol()));
            assertTest("parseValidLine - status", entry.status() == 304);
            assertTest("parseValidLine - bodyBytesSent", entry.bodyBytesSent() == 0);
            assertTest("parseValidLine - httpReferer", "-".equals(entry.httpReferer()));
            assertTest("parseValidLine - httpUserAgent",
                    "Debian APT-HTTP/1.3 (0.8.16~exp12ubuntu10.21)".equals(entry.httpUserAgent()));
        }
    }

    private static void testParseInvalidLine() {
        NginxLogParser parser = new NginxLogParser();
        String line = "this is not a valid log line";
        Optional<LogEntry> result = parser.parse(line);
        assertTest("parseInvalidLine - isEmpty", result.isEmpty());
    }

    private static void testParseEmptyLine() {
        NginxLogParser parser = new NginxLogParser();
        Optional<LogEntry> result = parser.parse("");
        assertTest("parseEmptyLine - isEmpty", result.isEmpty());
    }

    private static void testParseNullLine() {
        NginxLogParser parser = new NginxLogParser();
        Optional<LogEntry> result = parser.parse(null);
        assertTest("parseNullLine - isEmpty", result.isEmpty());
    }

    private static void testParseLineWithDash() {
        NginxLogParser parser = new NginxLogParser();
        String line = "80.91.33.133 - - [17/May/2015:08:05:24 +0000] \"GET /downloads/product_1 HTTP/1.1\" 304 0 \"-\" \"Debian APT-HTTP/1.3 (0.8.16~exp12ubuntu10.17)\"";
        Optional<LogEntry> result = parser.parse(line);
        assertTest("parseLineWithDash - isPresent", result.isPresent());
        assertTest("parseLineWithDash - remoteUser is dash", "-".equals(result.get().remoteUser()));
    }

    private static void testParseLineExtractsResourceWithoutMethod() {
        NginxLogParser parser = new NginxLogParser();
        String line = "10.0.0.1 - admin [17/May/2015:08:05:32 +0000] \"POST /api/upload HTTP/1.1\" 200 1024 \"http://example.com\" \"Mozilla/5.0\"";
        Optional<LogEntry> result = parser.parse(line);
        assertTest("parseResource - isPresent", result.isPresent());
        if (result.isPresent()) {
            assertTest("parseResource - resource without method", "/api/upload".equals(result.get().resource()));
            assertTest("parseResource - method extracted", "POST".equals(result.get().method()));
        }
    }

    private static void testStatisticsCollector() {
        NginxLogParser parser = new NginxLogParser();
        StatisticsCollector collector = new StatisticsCollector();

        String[] lines = {
                "93.180.71.3 - - [17/May/2015:08:05:32 +0000] \"GET /downloads/product_1 HTTP/1.1\" 304 0 \"-\" \"Debian APT-HTTP/1.3 (0.8.16~exp12ubuntu10.21)\"",
                "217.168.17.5 - - [17/May/2015:08:05:34 +0000] \"GET /downloads/product_1 HTTP/1.1\" 200 490 \"-\" \"Debian APT-HTTP/1.3 (0.8.10.3)\"",
                "217.168.17.5 - - [17/May/2015:08:05:09 +0000] \"GET /downloads/product_2 HTTP/1.1\" 200 490 \"-\" \"Debian APT-HTTP/1.3 (0.8.10.3)\"",
                "217.168.17.5 - - [17/May/2015:08:05:02 +0000] \"GET /downloads/product_2 HTTP/1.1\" 404 337 \"-\" \"Debian APT-HTTP/1.3 (0.8.10.3)\""
        };

        for (String line : lines) {
            parser.parse(line).ifPresent(collector::accept);
        }

        LogStatistics stats = collector.build(List.of("test.log"));

        assertTest("collector - totalRequests", stats.totalRequestsCount() == 4);
        assertTest("collector - files", stats.files().size() == 1 && "test.log".equals(stats.files().get(0)));
        assertTest("collector - maxResponseSize", stats.maxResponseSize() == 490.0);
        assertTest("collector - averageResponseSize",
                Math.abs(stats.averageResponseSize() - 329.25) < 0.01);
        assertTest("collector - resources count", stats.resources().size() == 2);
        assertTest("collector - top resource",
                "/downloads/product_1".equals(stats.resources().get(0).resource()));
        assertTest("collector - top resource count", stats.resources().get(0).totalRequestsCount() == 2);
        assertTest("collector - responseCodes count", stats.responseCodes().size() == 3);
        assertTest("collector - dateDistribution size", stats.requestsPerDate().size() == 1);
    }

    private static void testStatisticsCollectorEmpty() {
        StatisticsCollector collector = new StatisticsCollector();
        LogStatistics stats = collector.build(List.of());

        assertTest("collectorEmpty - totalRequests", stats.totalRequestsCount() == 0);
        assertTest("collectorEmpty - averageResponseSize", stats.averageResponseSize() == 0.0);
        assertTest("collectorEmpty - resources empty", stats.resources().isEmpty());
        assertTest("collectorEmpty - startDate null", stats.startDate() == null);
        assertTest("collectorEmpty - endDate null", stats.endDate() == null);
    }

    private static void testStatisticsCollectorStartEndDate() {
        NginxLogParser parser = new NginxLogParser();
        StatisticsCollector collector = new StatisticsCollector();

        String[] lines = {
                "93.180.71.3 - - [17/May/2015:08:05:32 +0000] \"GET /downloads/product_1 HTTP/1.1\" 304 0 \"-\" \"Debian APT-HTTP/1.3 (0.8.16~exp12ubuntu10.21)\"",
                "217.168.17.5 - - [18/May/2015:08:05:34 +0000] \"GET /downloads/product_1 HTTP/1.1\" 200 490 \"-\" \"Debian APT-HTTP/1.3 (0.8.10.3)\""
        };

        for (String line : lines) {
            parser.parse(line).ifPresent(collector::accept);
        }

        LogStatistics stats = collector.build(List.of("test.log"));
        assertTest("collector startDate", LocalDate.of(2015, 5, 17).equals(stats.startDate()));
        assertTest("collector endDate", LocalDate.of(2015, 5, 18).equals(stats.endDate()));
    }

    private static void testStatisticsCollectorTop10Resources() {
        StatisticsCollector collector = new StatisticsCollector();
        NginxLogParser parser = new NginxLogParser();

        String template = "10.0.0.1 - - [17/May/2015:08:05:32 +0000] \"GET /resource_%d HTTP/1.1\" 200 100 \"-\" \"TestAgent\"";
        for (int r = 1; r <= 12; r++) {
            for (int j = 0; j < r; j++) {
                String line = String.format(template, r);
                parser.parse(line).ifPresent(collector::accept);
            }
        }

        LogStatistics stats = collector.build(List.of("test.log"));
        assertTest("top10 - limited to 10", stats.resources().size() == 10);
        assertTest("top10 - highest first", stats.resources().get(0).totalRequestsCount() == 12);
    }

    private static void testStatisticsCollectorDateDistributionPercentage() {
        NginxLogParser parser = new NginxLogParser();
        StatisticsCollector collector = new StatisticsCollector();

        String day1 = "10.0.0.1 - - [17/May/2015:08:05:32 +0000] \"GET /test HTTP/1.1\" 200 100 \"-\" \"Agent\"";
        String day2 = "10.0.0.1 - - [18/May/2015:08:05:32 +0000] \"GET /test HTTP/1.1\" 200 100 \"-\" \"Agent\"";

        for (int i = 0; i < 3; i++) parser.parse(day1).ifPresent(collector::accept);
        for (int i = 0; i < 7; i++) parser.parse(day2).ifPresent(collector::accept);

        LogStatistics stats = collector.build(List.of("test.log"));
        assertTest("datePercentage - day1 30%", Math.abs(stats.requestsPerDate().get(0).totalRequestsPercentage() - 30.0) < 0.01);
        assertTest("datePercentage - day2 70%", Math.abs(stats.requestsPerDate().get(1).totalRequestsPercentage() - 70.0) < 0.01);
        assertTest("datePercentage - day1 weekday Sunday", "Sunday".equals(stats.requestsPerDate().get(0).weekday()));
        assertTest("datePercentage - day2 weekday Monday", "Monday".equals(stats.requestsPerDate().get(1).weekday()));
    }


    private static void testTDigestSimple() {
        TDigest digest = new TDigest();
        for (int i = 1; i <= 100; i++) {
            digest.add(i);
        }

        double median = digest.quantile(0.5);
        assertTest("tdigest - median approx 50", Math.abs(median - 50.0) < 5.0);

        double p95 = digest.quantile(0.95);
        assertTest("tdigest - p95 approx 95", Math.abs(p95 - 95.0) < 10.0);
    }

    private static void testTDigestP95() {
        TDigest digest = new TDigest();
        for (int i = 0; i < 1000; i++) {
            digest.add(100);
        }

        double p95 = digest.quantile(0.95);
        assertTest("tdigest p95 same values", Math.abs(p95 - 100.0) < 1.0);
    }

    private static void testTDigestLargeDataset() {
        TDigest digest = new TDigest(200);
        for (int i = 1; i <= 10000; i++) {
            digest.add(i);
        }

        double median = digest.quantile(0.5);
        assertTest("tdigest large - median approx 5000", Math.abs(median - 5000.0) < 500.0);

        double p95 = digest.quantile(0.95);
        assertTest("tdigest large - p95 approx 9500", Math.abs(p95 - 9500.0) < 500.0);

        double p99 = digest.quantile(0.99);
        assertTest("tdigest large - p99 approx 9900", Math.abs(p99 - 9900.0) < 500.0);
    }

    private static void testTDigestSingleValue() {
        TDigest digest = new TDigest();
        digest.add(42);
        assertTest("tdigest single - median is 42", Math.abs(digest.quantile(0.5) - 42.0) < 0.01);
        assertTest("tdigest single - p95 is 42", Math.abs(digest.quantile(0.95) - 42.0) < 0.01);
    }

    private static void testTDigestEmpty() {
        TDigest digest = new TDigest();
        assertTest("tdigest empty - quantile is 0", digest.quantile(0.5) == 0.0);
    }

    private static void testTDigestCount() {
        TDigest digest = new TDigest();
        for (int i = 0; i < 250; i++) {
            digest.add(i);
        }
        assertTest("tdigest count", digest.count() == 250);
    }


    private static void testJsonFormatter() {
        LogStatistics stats = createTestStatistics();
        JsonOutputFormatter formatter = new JsonOutputFormatter();
        String json = formatter.format(stats);

        assertTest("json - contains totalRequestsCount", json.contains("\"totalRequestsCount\": 4"));
        assertTest("json - contains files", json.contains("\"files\""));
        assertTest("json - contains responseSizeInBytes", json.contains("\"responseSizeInBytes\""));
        assertTest("json - contains resources", json.contains("\"resources\""));
        assertTest("json - contains responseCodes", json.contains("\"responseCodes\""));
        assertTest("json - contains requestsPerDate", json.contains("\"requestsPerDate\""));
    }

    private static void testJsonFormatterSchema() {
        LogStatistics stats = createTestStatistics();
        JsonOutputFormatter formatter = new JsonOutputFormatter();
        String json = formatter.format(stats);

        assertTest("json schema - has average", json.contains("\"average\":"));
        assertTest("json schema - has max", json.contains("\"max\":"));
        assertTest("json schema - has p95", json.contains("\"p95\":"));
        assertTest("json schema - has resource field", json.contains("\"resource\":"));
        assertTest("json schema - has code field", json.contains("\"code\":"));
        assertTest("json schema - has totalResponsesCount", json.contains("\"totalResponsesCount\":"));
        assertTest("json schema - has date", json.contains("\"date\":"));
        assertTest("json schema - has weekday", json.contains("\"weekday\":"));
        assertTest("json schema - has totalRequestsPercentage", json.contains("\"totalRequestsPercentage\":"));
        assertTest("json schema - has startDate", json.contains("\"startDate\":"));
        assertTest("json schema - has endDate", json.contains("\"endDate\":"));
    }

    private static void testJsonFormatterPrecision() {
        LogStatistics stats = createTestStatistics();
        JsonOutputFormatter formatter = new JsonOutputFormatter();
        String json = formatter.format(stats);

        assertTest("json precision - average has 2 decimals", json.contains("329.25"));
        assertTest("json precision - max has 2 decimals", json.contains("490.00"));
    }

    private static void testMarkdownFormatter() {
        LogStatistics stats = createTestStatistics();
        MarkdownOutputFormatter formatter = new MarkdownOutputFormatter();
        String md = formatter.format(stats);

        assertTest("markdown - contains header", md.contains("#### Общая информация"));
        assertTest("markdown - contains resources header", md.contains("#### Запрашиваемые ресурсы"));
        assertTest("markdown - contains codes header", md.contains("#### Коды ответа"));
        assertTest("markdown - contains date header", md.contains("#### Распределение запросов по датам"));
        assertTest("markdown - contains table separator", md.contains("|:---------------------:|"));
    }

    private static void testMarkdownFormatterTables() {
        LogStatistics stats = createTestStatistics();
        MarkdownOutputFormatter formatter = new MarkdownOutputFormatter();
        String md = formatter.format(stats);

        assertTest("markdown table - contains file name", md.contains("test.log"));
        assertTest("markdown table - contains resource", md.contains("/downloads/product_1"));
        assertTest("markdown table - contains status code 200", md.contains("| 200 |"));
        assertTest("markdown table - contains status name OK", md.contains("OK"));
        assertTest("markdown table - contains Not Found", md.contains("Not Found"));
        assertTest("markdown table - contains date", md.contains("17.05.2015"));
        assertTest("markdown table - contains weekday", md.contains("Sunday"));
        assertTest("markdown table - contains percentage", md.contains("%"));
        assertTest("markdown table - average has 2 decimals", md.contains("329.25b"));
        assertTest("markdown table - max has 2 decimals", md.contains("490.00b"));
    }

    private static void testAdocFormatter() {
        LogStatistics stats = createTestStatistics();
        AdocOutputFormatter formatter = new AdocOutputFormatter();
        String adoc = formatter.format(stats);

        assertTest("adoc - contains general section", adoc.contains("== Общая информация"));
        assertTest("adoc - contains resources section", adoc.contains("== Запрашиваемые ресурсы"));
        assertTest("adoc - contains response codes section", adoc.contains("== Коды ответа"));
        assertTest("adoc - contains date distribution section", adoc.contains("== Распределение запросов по датам"));
        assertTest("adoc - contains table markers", adoc.contains("|==="));
        assertTest("adoc - average has 2 decimals", adoc.contains("329.25b"));
    }

    private static void testOutputFormatterFactory() {
        OutputFormatter jsonFmt = OutputFormatterFactory.create("json");
        assertTest("factory - json type", jsonFmt instanceof JsonOutputFormatter);

        OutputFormatter mdFmt = OutputFormatterFactory.create("markdown");
        assertTest("factory - markdown type", mdFmt instanceof MarkdownOutputFormatter);

        OutputFormatter adocFmt = OutputFormatterFactory.create("adoc");
        assertTest("factory - adoc type", adocFmt instanceof AdocOutputFormatter);

        OutputFormatter jsonUpper = OutputFormatterFactory.create("JSON");
        assertTest("factory - case insensitive", jsonUpper instanceof JsonOutputFormatter);
    }

    private static void testOutputFormatterFactoryInvalid() {
        boolean thrown = false;
        try {
            OutputFormatterFactory.create("xml");
        } catch (IllegalArgumentException e) {
            thrown = true;
        }
        assertTest("factory - invalid format throws", thrown);
    }


    private static void testCliArgsParsing() {
        String[] args = {"--path", "logs/test.log", "--format", "json", "--output", "report.json",
                "--from", "2015-05-17", "--to", "2015-05-18"};
        CliArgs cliArgs = CliArgs.parse(args);

        assertTest("cliArgs - path", cliArgs.paths().size() == 1 && "logs/test.log".equals(cliArgs.paths().get(0)));
        assertTest("cliArgs - format", "json".equals(cliArgs.format()));
        assertTest("cliArgs - output", "report.json".equals(cliArgs.output()));
        assertTest("cliArgs - from", cliArgs.from() != null && cliArgs.from().toString().equals("2015-05-17"));
        assertTest("cliArgs - to", cliArgs.to() != null && cliArgs.to().toString().equals("2015-05-18"));
    }

    private static void testCliArgsMinimal() {
        String[] args = {"--path", "logs/test.log"};
        CliArgs cliArgs = CliArgs.parse(args);

        assertTest("cliArgsMinimal - path", cliArgs.paths().size() == 1);
        assertTest("cliArgsMinimal - format is null", cliArgs.format() == null);
        assertTest("cliArgsMinimal - output null", cliArgs.output() == null);
        assertTest("cliArgsMinimal - from null", cliArgs.from() == null);
        assertTest("cliArgsMinimal - to null", cliArgs.to() == null);
    }

    private static void testCliArgsMultiplePaths() {
        String[] args = {"--path", "file1.log", "file2.log", "file3.log", "--format", "json"};
        CliArgs cliArgs = CliArgs.parse(args);

        assertTest("cliArgsMulti - 3 paths", cliArgs.paths().size() == 3);
        assertTest("cliArgsMulti - path1", "file1.log".equals(cliArgs.paths().get(0)));
        assertTest("cliArgsMulti - path2", "file2.log".equals(cliArgs.paths().get(1)));
        assertTest("cliArgsMulti - path3", "file3.log".equals(cliArgs.paths().get(2)));
    }

    private static void testCliArgsShortFlags() {
        String[] args = {"-p", "logs/test.log", "-f", "json", "-o", "out.json"};
        CliArgs cliArgs = CliArgs.parse(args);

        assertTest("cliArgsShort - path", cliArgs.paths().size() == 1);
        assertTest("cliArgsShort - format", "json".equals(cliArgs.format()));
        assertTest("cliArgsShort - output", "out.json".equals(cliArgs.output()));
    }

    private static void testCliArgsInvalidDate() {
        boolean thrown = false;
        try {
            CliArgs.parse(new String[]{"--path", "test.log", "--from", "not-a-date"});
        } catch (IllegalArgumentException e) {
            thrown = true;
        }
        assertTest("cliArgs - invalid date throws", thrown);
    }

    private static void testCliArgsMissingPathValue() {
        boolean thrown = false;
        try {
            CliArgs.parse(new String[]{"--path", "--format", "json"});
        } catch (IllegalArgumentException e) {
            thrown = true;
        }
        assertTest("cliArgs - missing path value throws", thrown);
    }

    private static void testCliArgsMissingFormatValue() {
        boolean thrown = false;
        try {
            CliArgs.parse(new String[]{"--path", "test.log", "--format"});
        } catch (IllegalArgumentException e) {
            thrown = true;
        }
        assertTest("cliArgs - missing format value throws", thrown);
    }

    private static void testCliArgsUnknownParam() {
        boolean thrown = false;
        try {
            CliArgs.parse(new String[]{"--unknown", "value"});
        } catch (IllegalArgumentException e) {
            thrown = true;
        }
        assertTest("cliArgs - unknown param throws", thrown);
    }

    private static void testCliArgsFormatNotSpecified() {
        CliArgs cliArgs = CliArgs.parse(new String[]{"--path", "test.log"});
        assertTest("cliArgs - format not specified", cliArgs.format() == null);
    }


    private static void testValidatorNoPaths() {
        boolean thrown = false;
        try {
            CliArgs args = CliArgs.parse(new String[]{});
            CliValidator.validate(args);
        } catch (IllegalArgumentException e) {
            thrown = true;
        }
        assertTest("validator - no paths throws", thrown);
    }

    private static void testValidatorNoFormat() {
        boolean thrown = false;
        try {
            CliArgs args = CliArgs.parse(new String[]{"--path", "test.log", "--output", "/tmp/test_no_format.json"});
            CliValidator.validate(args);
        } catch (IllegalArgumentException e) {
            thrown = true;
        }
        assertTest("validator - no format throws", thrown);
    }

    private static void testValidatorNoOutput() {
        boolean thrown = false;
        try {
            CliArgs args = CliArgs.parse(new String[]{"--path", "test.log", "--format", "json"});
            CliValidator.validate(args);
        } catch (IllegalArgumentException e) {
            thrown = true;
        }
        assertTest("validator - no output throws", thrown);
    }

    private static void testValidatorInvalidFormat() {
        boolean thrown = false;
        try {
            CliArgs args = CliArgs.parse(new String[]{"--path", "test.log", "--format", "xml", "--output", "/tmp/test.xml"});
            CliValidator.validate(args);
        } catch (IllegalArgumentException e) {
            thrown = true;
        }
        assertTest("validator - invalid format throws", thrown);
    }

    private static void testValidatorAdocOutputExtension() {
        boolean thrown = false;
        try {
            String output = "/tmp/loganalyser_adoc_" + System.nanoTime() + ".ad";
            CliArgs args = CliArgs.parse(new String[]{"--path", "test.log", "--format", "adoc", "--output", output});
            CliValidator.validate(args);
        } catch (IllegalArgumentException e) {
            thrown = true;
        }
        assertTest("validator - adoc extension accepted", !thrown);
    }

    private static void testValidatorOutputExtensionMismatch() {
        boolean thrown = false;
        try {
            CliArgs args = CliArgs.parse(new String[]{"--path", "test.log", "--format", "json", "--output", "/tmp/loganalyser_test_output_12345.md"});
            CliValidator.validate(args);
        } catch (IllegalArgumentException e) {
            thrown = true;
        }
        assertTest("validator - extension mismatch throws", thrown);
    }

    private static void testValidatorDateFromAfterTo() {
        boolean thrown = false;
        try {
            String output = "/tmp/loganalyser_date_" + System.nanoTime() + ".md";
            CliArgs args = CliArgs.parse(new String[]{
                    "--path", "test.log",
                    "--format", "markdown",
                    "--output", output,
                    "--from", "2025-01-10",
                    "--to", "2025-01-05"
            });
            CliValidator.validate(args);
        } catch (IllegalArgumentException e) {
            thrown = true;
        }
        assertTest("validator - from > to throws", thrown);
    }

    private static void testValidatorValidInput() {
        boolean thrown = false;
        try {
            String output = "/tmp/loganalyser_valid_" + System.nanoTime() + ".md";
            CliArgs args = CliArgs.parse(new String[]{
                    "--path", "logs/test_access.log",
                    "--format", "markdown",
                    "--output", output
            });
            CliValidator.validate(args);
        } catch (Exception e) {
            thrown = true;
        }
        assertTest("validator - valid input OK", !thrown);
    }


    private static void testLogFileResolverExistingFile() {
        LogFileResolver resolver = new LogFileResolver();
        List<Path> files = resolver.resolve(List.of("logs/test_access.log"));
        assertTest("resolver - existing file found", files.size() == 1);
        assertTest("resolver - correct file", files.get(0).getFileName().toString().equals("test_access.log"));
    }

    private static void testLogFileResolverGlob() {
        LogFileResolver resolver = new LogFileResolver();
        List<Path> files = resolver.resolve(List.of("logs/*.log"));
        assertTest("resolver - glob finds files", !files.isEmpty());
        assertTest("resolver - glob finds test_access.log",
                files.stream().anyMatch(f -> f.getFileName().toString().equals("test_access.log")));
    }

    private static void testLogFileResolverGlobUnsupportedExtension() {
        boolean thrown = false;
        Path tempDir = null;
        try {
            tempDir = Files.createTempDirectory("loganalyser_resolver_");
            Files.writeString(tempDir.resolve("ok.log"), "test");
            Files.writeString(tempDir.resolve("bad.csv"), "test");
            LogFileResolver resolver = new LogFileResolver();
            resolver.resolve(List.of(tempDir + "/*"));
        } catch (IllegalArgumentException e) {
            thrown = true;
        } catch (IOException e) {
            thrown = false;
        } finally {
            if (tempDir != null) {
                try {
                    Files.deleteIfExists(tempDir.resolve("ok.log"));
                    Files.deleteIfExists(tempDir.resolve("bad.csv"));
                    Files.deleteIfExists(tempDir);
                } catch (IOException ignored) {
                }
            }
        }
        assertTest("resolver - glob unsupported extension throws", thrown);
    }

    private static void testLogFileResolverNotFound() {
        boolean thrown = false;
        try {
            LogFileResolver resolver = new LogFileResolver();
            resolver.resolve(List.of("nonexistent/file.log"));
        } catch (IllegalArgumentException e) {
            thrown = true;
        }
        assertTest("resolver - not found throws", thrown);
    }


    private static void testHttpStatusCodesKnown() {
        assertTest("httpCodes - 200 OK", "OK".equals(HttpStatusCodes.getName(200)));
        assertTest("httpCodes - 404 Not Found", "Not Found".equals(HttpStatusCodes.getName(404)));
        assertTest("httpCodes - 304 Not Modified", "Not Modified".equals(HttpStatusCodes.getName(304)));
        assertTest("httpCodes - 500 Internal Server Error", "Internal Server Error".equals(HttpStatusCodes.getName(500)));
    }

    private static void testHttpStatusCodesUnknown() {
        assertTest("httpCodes - unknown returns Unknown", "Unknown".equals(HttpStatusCodes.getName(999)));
    }


    private static void testReportWriterToFile() {
        Path tempFile = null;
        try {
            tempFile = Files.createTempFile("loganalyser_test_", ".json");
            Files.delete(tempFile);
            ReportWriter.write("{\"test\": true}", tempFile.toString());
            String content = Files.readString(tempFile);
            assertTest("reportWriter - file created", Files.exists(tempFile));
            assertTest("reportWriter - content written", content.contains("\"test\": true"));
        } catch (IOException e) {
            assertTest("reportWriter - no exception", false);
        } finally {
            if (tempFile != null) {
                try {
                    Files.deleteIfExists(tempFile);
                } catch (IOException ignored) {
                }
            }
        }
    }


    private static void testDateRangeWithin() {
        OffsetDateTime dt = OffsetDateTime.parse("2015-05-17T08:00:00+00:00");
        LocalDate from = LocalDate.of(2015, 5, 16);
        LocalDate to = LocalDate.of(2015, 5, 18);
        assertTest("dateRange - within range", Main.isInDateRange(dt, from, to));
    }

    private static void testDateRangeBefore() {
        OffsetDateTime dt = OffsetDateTime.parse("2015-05-15T08:00:00+00:00");
        LocalDate from = LocalDate.of(2015, 5, 16);
        LocalDate to = LocalDate.of(2015, 5, 18);
        assertTest("dateRange - before range", !Main.isInDateRange(dt, from, to));
    }

    private static void testDateRangeAfter() {
        OffsetDateTime dt = OffsetDateTime.parse("2015-05-19T08:00:00+00:00");
        LocalDate from = LocalDate.of(2015, 5, 16);
        LocalDate to = LocalDate.of(2015, 5, 18);
        assertTest("dateRange - after range", !Main.isInDateRange(dt, from, to));
    }

    private static void testDateRangeNoFrom() {
        OffsetDateTime dt = OffsetDateTime.parse("2015-05-15T08:00:00+00:00");
        LocalDate to = LocalDate.of(2015, 5, 18);
        assertTest("dateRange - no from", Main.isInDateRange(dt, null, to));
    }

    private static void testDateRangeNoTo() {
        OffsetDateTime dt = OffsetDateTime.parse("2025-05-15T08:00:00+00:00");
        LocalDate from = LocalDate.of(2015, 5, 16);
        assertTest("dateRange - no to", Main.isInDateRange(dt, from, null));
    }

    private static void testDateRangeNoBounds() {
        OffsetDateTime dt = OffsetDateTime.parse("2015-05-17T08:00:00+00:00");
        assertTest("dateRange - no bounds", Main.isInDateRange(dt, null, null));
    }


    private static LogStatistics createTestStatistics() {
        NginxLogParser parser = new NginxLogParser();
        StatisticsCollector collector = new StatisticsCollector();

        String[] lines = {
                "93.180.71.3 - - [17/May/2015:08:05:32 +0000] \"GET /downloads/product_1 HTTP/1.1\" 304 0 \"-\" \"Debian APT-HTTP/1.3 (0.8.16~exp12ubuntu10.21)\"",
                "217.168.17.5 - - [17/May/2015:08:05:34 +0000] \"GET /downloads/product_1 HTTP/1.1\" 200 490 \"-\" \"Debian APT-HTTP/1.3 (0.8.10.3)\"",
                "217.168.17.5 - - [17/May/2015:08:05:09 +0000] \"GET /downloads/product_2 HTTP/1.1\" 200 490 \"-\" \"Debian APT-HTTP/1.3 (0.8.10.3)\"",
                "217.168.17.5 - - [17/May/2015:08:05:02 +0000] \"GET /downloads/product_2 HTTP/1.1\" 404 337 \"-\" \"Debian APT-HTTP/1.3 (0.8.10.3)\""
        };

        for (String line : lines) {
            parser.parse(line).ifPresent(collector::accept);
        }

        return collector.build(List.of("test.log"));
    }

    private static void assertTest(String name, boolean condition) {
        if (condition) {
            System.out.println("  ✅ " + name);
            passed++;
        } else {
            System.out.println("  ❌ " + name);
            failed++;
        }
    }
}
