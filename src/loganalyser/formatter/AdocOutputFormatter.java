package loganalyser.formatter;

import loganalyser.model.LogStatistics;
import loganalyser.model.LogStatistics.DateDistribution;
import loganalyser.model.LogStatistics.ResourceCount;
import loganalyser.model.LogStatistics.ResponseCodeCount;
import loganalyser.util.HttpStatusCodes;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class AdocOutputFormatter implements OutputFormatter {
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
        sb.append("== Общая информация\n\n");
        sb.append("[cols=\"1,1\",options=\"header\"]\n");
        sb.append("|===\n");
        sb.append("|Метрика |Значение\n");
        sb.append("|Файл(-ы) |").append(String.join(", ", stats.files())).append("\n");
        sb.append("|Начальная дата |").append(formatDate(stats.startDate())).append("\n");
        sb.append("|Конечная дата |").append(formatDate(stats.endDate())).append("\n");
        sb.append("|Количество запросов |").append(formatNumber(stats.totalRequestsCount())).append("\n");
        sb.append("|Средний размер ответа |").append(formatBytes(stats.averageResponseSize())).append("\n");
        sb.append("|Максимальный размер |").append(formatBytes(stats.maxResponseSize())).append("\n");
        sb.append("|95p размера ответа |").append(formatBytes(stats.p95ResponseSize())).append("\n");
        sb.append("|===\n");
    }

    private void formatResources(StringBuilder sb, LogStatistics stats) {
        sb.append("== Запрашиваемые ресурсы\n\n");
        sb.append("[cols=\"2,1\",options=\"header\"]\n");
        sb.append("|===\n");
        sb.append("|Ресурс |Количество\n");
        for (ResourceCount resource : stats.resources()) {
            sb.append("|").append(resource.resource())
                    .append(" |").append(formatNumber(resource.totalRequestsCount())).append("\n");
        }
        sb.append("|===\n");
    }

    private void formatResponseCodes(StringBuilder sb, LogStatistics stats) {
        sb.append("== Коды ответа\n\n");
        sb.append("[cols=\"1,2,1\",options=\"header\"]\n");
        sb.append("|===\n");
        sb.append("|Код |Имя |Количество\n");
        for (ResponseCodeCount code : stats.responseCodes()) {
            sb.append("|").append(code.code())
                    .append(" |").append(HttpStatusCodes.getName(code.code()))
                    .append(" |").append(formatNumber(code.totalResponsesCount())).append("\n");
        }
        sb.append("|===\n");
    }

    private void formatDateDistribution(StringBuilder sb, LogStatistics stats) {
        sb.append("== Распределение запросов по датам\n\n");
        sb.append("[cols=\"1,1,1,1\",options=\"header\"]\n");
        sb.append("|===\n");
        sb.append("|Дата |День недели |Количество |Процент\n");
        for (DateDistribution distribution : stats.requestsPerDate()) {
            sb.append("|").append(distribution.date().format(DATE_FORMAT))
                    .append(" |").append(distribution.weekday())
                    .append(" |").append(formatNumber(distribution.totalRequestsCount()))
                    .append(" |").append(formatPercent(distribution.totalRequestsPercentage()))
                    .append("\n");
        }
        sb.append("|===\n");
    }

    private String formatDate(java.time.LocalDate date) {
        return date == null ? "-" : date.format(DATE_FORMAT);
    }

    private String formatBytes(double value) {
        return String.format(Locale.US, "%.2fb", value);
    }

    private String formatPercent(double value) {
        return String.format(Locale.US, "%.2f%%", value);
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
}
