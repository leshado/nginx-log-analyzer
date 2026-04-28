package loganalyser.io;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Logger;

public class ReportWriter {
    private static final Logger LOGGER = Logger.getLogger(ReportWriter.class.getName());

    private ReportWriter() {
    }

    public static void write(String result, String output) throws IOException {
        if (output != null) {
            Path outputPath = Path.of(output);
            Files.writeString(outputPath, result);
            LOGGER.info("Результат сохранён в файл: " + output);
        } else {
            System.out.println(result);
            LOGGER.info("Результат выведен в stdout.");
        }
    }
}
