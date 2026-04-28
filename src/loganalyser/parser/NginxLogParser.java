package loganalyser.parser;

import loganalyser.model.LogEntry;

import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Optional;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class NginxLogParser {
    private static final Logger LOGGER = Logger.getLogger(NginxLogParser.class.getName());

    private static final Pattern LOG_PATTERN = Pattern.compile(
            "^(\\S+) - (\\S+) \\[(.+?)] \"(\\S+) (\\S+) (\\S+)\" (\\d{3}) (\\d+) \"(.+?)\" \"(.+?)\"$"
    );

    private static final DateTimeFormatter NGINX_DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd/MMM/yyyy:HH:mm:ss Z", Locale.ENGLISH);

    public Optional<LogEntry> parse(String line) {
        if (line == null || line.isBlank()) {
            return Optional.empty();
        }

        Matcher matcher = LOG_PATTERN.matcher(line);
        if (!matcher.matches()) {
            LOGGER.warning("Строка не соответствует формату NGINX лога: " + line);
            return Optional.empty();
        }

        try {
            String remoteAddr = matcher.group(1);
            String remoteUser = matcher.group(2);
            OffsetDateTime timeLocal = OffsetDateTime.parse(matcher.group(3), NGINX_DATE_FORMAT);
            String method = matcher.group(4);
            String resource = matcher.group(5);
            String protocol = matcher.group(6);
            int status = Integer.parseInt(matcher.group(7));
            long bodyBytesSent = Long.parseLong(matcher.group(8));
            String httpReferer = matcher.group(9);
            String httpUserAgent = matcher.group(10);

            return Optional.of(new LogEntry(
                    remoteAddr, remoteUser, timeLocal, method, resource, protocol,
                    status, bodyBytesSent, httpReferer, httpUserAgent
            ));
        } catch (Exception e) {
            LOGGER.warning("Ошибка при разборе строки лога: " + e.getMessage());
            return Optional.empty();
        }
    }
}
