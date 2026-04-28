package loganalyser.model;

import java.time.OffsetDateTime;

public record LogEntry(
        String remoteAddr,
        String remoteUser,
        OffsetDateTime timeLocal,
        String method,
        String resource,
        String protocol,
        int status,
        long bodyBytesSent,
        String httpReferer,
        String httpUserAgent
) {
}
