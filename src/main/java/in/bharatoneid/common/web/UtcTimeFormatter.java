package in.bharatoneid.common.web;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.springframework.stereotype.Component;

/** Formats stored UTC instants in a readable, explicitly labeled form for HTML pages. */
@Component("utcTime")
public class UtcTimeFormatter {

    private static final DateTimeFormatter DISPLAY_FORMAT = DateTimeFormatter
            .ofPattern("d MMM yyyy, h:mm a 'UTC'", Locale.ENGLISH)
            .withZone(ZoneOffset.UTC);

    public String format(Instant instant) {
        return instant == null ? "" : DISPLAY_FORMAT.format(instant);
    }
}
