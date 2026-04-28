package loganalyser.formatter;

import loganalyser.model.LogStatistics;
import loganalyser.model.LogStatistics.DateDistribution;
import loganalyser.model.LogStatistics.ResourceCount;
import loganalyser.model.LogStatistics.ResponseCodeCount;
import loganalyser.util.HttpStatusCodes;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class MarkdownOutputFormatter implements OutputFormatter {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    @Override
    public String format(LogStatistics stats) {
        StringBuilder sb = new StringBuilder();
        formatGeneralInfo(sb, stats);
        sb.append("\n");
        formatResources(sb, stats);
        sb.append("\n");
        formatResponseCodes(sb, stats);
        sb.append("\n");
        formatDateDistribution(sb, stats);
        return sb.toString();
    }

    private void formatGeneralInfo(StringBuilder sb, LogStatistics stats) {
        sb.append("#### Общая информация\n\n");
        sb.append("|        Метрика        |     Значение |\n");
        sb.append("|:---------------------:|-------------:|\n");

        String filesStr = String.join(", ", stats.files());
        sb.append("|       Файл(-ы)        | ").append(filesStr).append(" |\n");

        String fromDate = stats.startDate() != null ? stats.startDate().format(DATE_FORMAT) : "-";
        String toDate = stats.endDate() != null ? stats.endDate().format(DATE_FORMAT) : "-";
        sb.append("|    Начальная дата     | ").append(fromDate).append(" |\n");
        sb.append("|     Конечная дата     | ").append(toDate).append(" |\n");

        sb.append("|  Количество запросов  | ").append(formatNumber(stats.totalRequestsCount())).append(" |\n");
        sb.append("| Средний размер ответа | ").append(formatBytes(stats.averageResponseSize())).append(" |\n");
        sb.append("| Максимальный размер   | ").append(formatBytes(stats.maxResponseSize())).append(" |\n");
        sb.append("|  95p размера ответа   | ").append(formatBytes(stats.p95ResponseSize())).append(" |\n");
    }

    private void formatResources(StringBuilder sb, LogStatistics stats) {
        sb.append("#### Запрашиваемые ресурсы\n\n");
        sb.append("|     Ресурс      | Количество |\n");
        sb.append("|:---------------:|-----------:|\n");

        for (ResourceCount rc : stats.resources()) {
            sb.append("| ").append(rc.resource()).append(" | ")
                    .append(formatNumber(rc.totalRequestsCount())).append(" |\n");
        }
    }

    private void formatResponseCodes(StringBuilder sb, LogStatistics stats) {
        sb.append("#### Коды ответа\n\n");
        sb.append("| Код |          Имя          | Количество |\n");
        sb.append("|:---:|:---------------------:|-----------:|\n");

        for (ResponseCodeCount rcc : stats.responseCodes()) {
            String name = HttpStatusCodes.getName(rcc.code());
            sb.append("| ").append(rcc.code()).append(" | ")
                    .append(name).append(" | ")
                    .append(formatNumber(rcc.totalResponsesCount())).append(" |\n");
        }
    }

    private void formatDateDistribution(StringBuilder sb, LogStatistics stats) {
        sb.append("#### Распределение запросов по датам\n\n");
        sb.append("|    Дата    |  День недели  | Количество | Процент |\n");
        sb.append("|:----------:|:-------------:|-----------:|--------:|\n");

        for (DateDistribution dd : stats.requestsPerDate()) {
            sb.append("| ").append(dd.date().format(DATE_FORMAT)).append(" | ")
                    .append(dd.weekday()).append(" | ")
                    .append(formatNumber(dd.totalRequestsCount())).append(" | ")
                    .append(String.format(Locale.US, "%.2f%%", dd.totalRequestsPercentage())).append(" |\n");
        }
    }

    private String formatNumber(long number) {
        if (number < 1000) {
            return String.valueOf(number);
        }
        String numStr = String.valueOf(number);
        StringBuilder sb = new StringBuilder();
        int count = 0;
        for (int i = numStr.length() - 1; i >= 0; i--) {
            sb.insert(0, numStr.charAt(i));
            count++;
            if (count % 3 == 0 && i > 0) {
                sb.insert(0, '_');
            }
        }
        return sb.toString();
    }

    private String formatBytes(double bytes) {
        return String.format(Locale.US, "%.2fb", bytes);
    }
}
