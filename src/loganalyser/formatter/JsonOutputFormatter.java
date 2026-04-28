package loganalyser.formatter;

import loganalyser.model.LogStatistics;
import loganalyser.model.LogStatistics.DateDistribution;
import loganalyser.model.LogStatistics.ResourceCount;
import loganalyser.model.LogStatistics.ResponseCodeCount;

import java.util.Locale;

public class JsonOutputFormatter implements OutputFormatter {

    @Override
    public String format(LogStatistics stats) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\n");

        sb.append("  \"files\": [\n");
        for (int i = 0; i < stats.files().size(); i++) {
            sb.append("    \"").append(escapeJson(stats.files().get(i))).append("\"");
            if (i < stats.files().size() - 1) sb.append(",");
            sb.append("\n");
        }
        sb.append("  ],\n");

        if (stats.startDate() != null) {
            sb.append("  \"startDate\": \"").append(stats.startDate()).append("\",\n");
        } else {
            sb.append("  \"startDate\": null,\n");
        }
        if (stats.endDate() != null) {
            sb.append("  \"endDate\": \"").append(stats.endDate()).append("\",\n");
        } else {
            sb.append("  \"endDate\": null,\n");
        }

        sb.append("  \"totalRequestsCount\": ").append(stats.totalRequestsCount()).append(",\n");
        sb.append("  \"responseSizeInBytes\": {\n");
        sb.append("    \"average\": ").append(formatDouble(stats.averageResponseSize())).append(",\n");
        sb.append("    \"max\": ").append(formatDouble(stats.maxResponseSize())).append(",\n");
        sb.append("    \"p95\": ").append(formatDouble(stats.p95ResponseSize())).append("\n");
        sb.append("  },\n");

        sb.append("  \"resources\": [\n");
        for (int i = 0; i < stats.resources().size(); i++) {
            ResourceCount rc = stats.resources().get(i);
            sb.append("    {\n");
            sb.append("      \"resource\": \"").append(escapeJson(rc.resource())).append("\",\n");
            sb.append("      \"totalRequestsCount\": ").append(rc.totalRequestsCount()).append("\n");
            sb.append("    }");
            if (i < stats.resources().size() - 1) sb.append(",");
            sb.append("\n");
        }
        sb.append("  ],\n");

        sb.append("  \"responseCodes\": [\n");
        for (int i = 0; i < stats.responseCodes().size(); i++) {
            ResponseCodeCount rcc = stats.responseCodes().get(i);
            sb.append("    {\n");
            sb.append("      \"code\": ").append(rcc.code()).append(",\n");
            sb.append("      \"totalResponsesCount\": ").append(rcc.totalResponsesCount()).append("\n");
            sb.append("    }");
            if (i < stats.responseCodes().size() - 1) sb.append(",");
            sb.append("\n");
        }
        sb.append("  ],\n");

        sb.append("  \"requestsPerDate\": [\n");
        for (int i = 0; i < stats.requestsPerDate().size(); i++) {
            DateDistribution dd = stats.requestsPerDate().get(i);
            sb.append("    {\n");
            sb.append("      \"date\": \"").append(dd.date()).append("\",\n");
            sb.append("      \"weekday\": \"").append(dd.weekday()).append("\",\n");
            sb.append("      \"totalRequestsCount\": ").append(dd.totalRequestsCount()).append(",\n");
            sb.append("      \"totalRequestsPercentage\": ").append(formatDouble(dd.totalRequestsPercentage())).append("\n");
            sb.append("    }");
            if (i < stats.requestsPerDate().size() - 1) sb.append(",");
            sb.append("\n");
        }
        sb.append("  ]\n");

        sb.append("}");
        return sb.toString();
    }

    private String formatDouble(double value) {
        return String.format(Locale.US, "%.2f", value);
    }

    private String escapeJson(String str) {
        if (str == null) return "";
        return str.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
