package loganalyser.formatter;

import loganalyser.model.LogStatistics;

public interface OutputFormatter {
    String format(LogStatistics statistics);
}
