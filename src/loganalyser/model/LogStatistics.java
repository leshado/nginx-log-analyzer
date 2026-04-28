package loganalyser.model;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public record LogStatistics(
        List<String> files,
        LocalDate startDate,
        LocalDate endDate,
        long totalRequestsCount,
        double averageResponseSize,
        double maxResponseSize,
        double p95ResponseSize,
        List<ResourceCount> resources,
        List<ResponseCodeCount> responseCodes,
        List<DateDistribution> requestsPerDate
) {
    public LogStatistics {
        files = List.copyOf(Objects.requireNonNull(files, "files"));
        resources = List.copyOf(Objects.requireNonNull(resources, "resources"));
        responseCodes = List.copyOf(Objects.requireNonNull(responseCodes, "responseCodes"));
        requestsPerDate = List.copyOf(Objects.requireNonNull(requestsPerDate, "requestsPerDate"));
    }

    public record ResourceCount(String resource, long totalRequestsCount) {
    }

    public record ResponseCodeCount(int code, long totalResponsesCount) {
    }

    public record DateDistribution(
            LocalDate date,
            String weekday,
            long totalRequestsCount,
            double totalRequestsPercentage
    ) {
    }
}
