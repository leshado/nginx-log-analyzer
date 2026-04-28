package loganalyser.stats;

import loganalyser.model.LogEntry;
import loganalyser.model.LogStatistics;
import loganalyser.model.LogStatistics.DateDistribution;
import loganalyser.model.LogStatistics.ResourceCount;
import loganalyser.model.LogStatistics.ResponseCodeCount;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.*;
import java.util.stream.Collectors;

public class StatisticsCollector {
    private long totalRequests = 0;
    private long totalBodyBytes = 0;
    private long maxBodyBytes = 0;
    private final TDigest tDigest = new TDigest(200);
    private final Map<String, Long> resourceCounts = new HashMap<>();
    private final Map<Integer, Long> responseCodeCounts = new HashMap<>();
    private final Map<LocalDate, Long> dateCounts = new TreeMap<>();
    private LocalDate minDate = null;
    private LocalDate maxDate = null;

    public void accept(LogEntry entry) {
        totalRequests++;
        totalBodyBytes += entry.bodyBytesSent();
        maxBodyBytes = Math.max(maxBodyBytes, entry.bodyBytesSent());

        tDigest.add(entry.bodyBytesSent());

        resourceCounts.merge(entry.resource(), 1L, Long::sum);
        responseCodeCounts.merge(entry.status(), 1L, Long::sum);

        LocalDate date = entry.timeLocal().toLocalDate();
        dateCounts.merge(date, 1L, Long::sum);

        if (minDate == null || date.isBefore(minDate)) {
            minDate = date;
        }
        if (maxDate == null || date.isAfter(maxDate)) {
            maxDate = date;
        }
    }

    public LogStatistics build(List<String> files) {
        double average = totalRequests > 0 ? roundToTwoDecimals((double) totalBodyBytes / totalRequests) : 0.0;
        double max = roundToTwoDecimals((double) maxBodyBytes);
        double p95 = roundToTwoDecimals(tDigest.quantile(0.95));

        List<ResourceCount> topResources = resourceCounts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(10)
                .map(e -> new ResourceCount(e.getKey(), e.getValue()))
                .collect(Collectors.toList());

        List<ResponseCodeCount> codes = responseCodeCounts.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(e -> new ResponseCodeCount(e.getKey(), e.getValue()))
                .collect(Collectors.toList());

        List<DateDistribution> dateDistributions = dateCounts.entrySet().stream()
                .map(e -> {
                    LocalDate date = e.getKey();
                    long count = e.getValue();
                    double percentage = roundToTwoDecimals(totalRequests > 0 ? (double) count / totalRequests * 100 : 0.0);
                    DayOfWeek dayOfWeek = date.getDayOfWeek();
                    String weekday = dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH);
                    return new DateDistribution(date, weekday, count, percentage);
                })
                .collect(Collectors.toList());

        return new LogStatistics(files, minDate, maxDate, totalRequests, average, max, p95,
                topResources, codes, dateDistributions);
    }

    private double roundToTwoDecimals(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}
