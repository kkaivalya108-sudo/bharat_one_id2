package in.bharatoneid.appointments;

import java.net.URI;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

/** Telegram entry point for fictional registration appointment booking. */
@Component
@ConditionalOnProperty(prefix = "oneid.telegram", name = "enabled", havingValue = "true")
public class TelegramAppointmentBot {

    private static final Logger log = LoggerFactory.getLogger(TelegramAppointmentBot.class);
    private final RegistrationAppointmentService appointments;
    private final JdbcTemplate jdbc;
    private final RestClient telegram = RestClient.create("https://api.telegram.org");

    @Value("${oneid.telegram.bot-token:}")
    private String botToken;

    public TelegramAppointmentBot(RegistrationAppointmentService appointments, JdbcTemplate jdbc) {
        this.appointments = appointments;
        this.jdbc = jdbc;
    }

    @Scheduled(fixedDelay = 2000)
    public void pollForPrivateMessages() {
        if (!StringUtils.hasText(botToken)) {
            return;
        }
        try {
            JsonNode response = telegram.get().uri(URI.create("https://api.telegram.org/bot" + botToken
                    + "/getUpdates?offset=" + currentOffset()
                    + "&timeout=20&allowed_updates=%5B%22message%22%5D"))
                    .retrieve().body(JsonNode.class);
            if (response == null || !response.path("ok").asBoolean()) {
                return;
            }
            for (JsonNode update : response.path("result")) {
                handle(update);
                saveOffset(update.path("update_id").asLong());
            }
        } catch (Exception ignored) {
            // Exceptions can contain the token-bearing Telegram API URL; never log their contents.
            log.warn("Telegram appointment polling failed; website functions remain available");
        }
    }

    @Scheduled(cron = "0 15 2 * * *", zone = "UTC")
    public void purgeExpiredBookingContacts() {
        appointments.purgeExpiredBookings();
    }

    private void handle(JsonNode update) {
        JsonNode message = update.path("message");
        if (!message.path("chat").path("type").asText().equals("private")) {
            return;
        }
        String chatId = message.path("chat").path("id").asText();
        String text = message.path("text").asText("").trim();
        String[] parts = text.split("\\s+", 2);
        String command = parts[0].toLowerCase();
        switch (command) {
            case "/start", "/help" -> send(chatId, helpText());
            case "/slots" -> send(chatId, listSlots());
            case "/book" -> send(chatId, book(parts.length > 1 ? parts[1] : "", chatId));
            case "/mybooking" -> send(chatId, currentBooking(chatId));
            case "/cancel" -> send(chatId, appointments.cancel(chatId)
                    ? "Your sample appointment is cancelled. The slot is available to someone else."
                    : "You do not have an active sample appointment to cancel.");
            default -> send(chatId, "I did not recognize that command. Send /help to see the appointment options.");
        }
    }

    private String listSlots() {
        List<RegistrationAppointmentService.AvailableSlot> slots = appointments.availableSlots();
        if (slots.isEmpty()) {
            return "There are no sample appointment times available right now.";
        }
        StringBuilder response = new StringBuilder("Sample times only — no real center is being booked.\n\n");
        for (var slot : slots) {
            response.append(appointments.describe(slot)).append("\nTo reserve: /book ")
                    .append(slot.slotCode()).append("\n\n");
        }
        return response.toString();
    }

    private String book(String slotCode, String chatId) {
        RegistrationAppointmentService.BookingResult result = appointments.book(slotCode.trim().toUpperCase(), chatId);
        return switch (result.outcome()) {
            case BOOKED -> "Sample appointment reserved.\n" + appointments.describe(result.booking())
                    + "\n\nThis is only a local demo reservation, not a real registration appointment. Use /cancel to cancel it.";
            case ALREADY_BOOKED -> "You already have an active sample appointment:\n"
                    + appointments.describe(result.booking()) + "\nUse /cancel before choosing another time.";
            case FULL -> "That sample time just filled up. Send /slots to choose another.";
            case UNAVAILABLE -> "I could not find an open sample time with that code. Send /slots to see the current choices.";
            case INVALID -> "That booking request is not valid. Send /slots and use a listed code.";
        };
    }

    private String currentBooking(String chatId) {
        var booking = appointments.findActiveBooking(chatId);
        return booking == null
                ? "You do not have an active sample appointment. Send /slots to see available times."
                : "Your sample appointment:\n" + appointments.describe(booking) + "\nUse /cancel if you need to release the slot.";
    }

    private String helpText() {
        return "Bharat OneID registration appointment demo. No OneID account or RFID card is needed to try this bot.\n"
                + "All listed centers and times are fictional and do not reserve a real-world appointment.\n\n"
                + "/slots — see sample times\n/book CODE — reserve one time\n/mybooking — view your reservation\n/cancel — cancel it\n\n"
                + "Do not send identity numbers, documents, passwords, or OTPs in this chat.";
    }

    private void send(String chatId, String text) {
        try {
            telegram.post().uri(URI.create("https://api.telegram.org/bot" + botToken + "/sendMessage"))
                    .body(Map.of("chat_id", chatId, "text", text))
                    .retrieve().toBodilessEntity();
        } catch (Exception ignored) {
            log.warn("Telegram appointment reply failed; no message content or chat identifier was logged");
        }
    }

    private long currentOffset() {
        return jdbc.query("SELECT state_value FROM telegram_bot_state WHERE state_key = 'appointment_update_offset'",
                (rs, row) -> Long.parseLong(rs.getString(1))).stream().findFirst().orElse(0L);
    }

    private void saveOffset(long updateId) {
        jdbc.update("""
                INSERT INTO telegram_bot_state (state_key, state_value, updated_at)
                VALUES ('appointment_update_offset', ?, ?)
                ON CONFLICT (state_key) DO UPDATE
                SET state_value = EXCLUDED.state_value, updated_at = EXCLUDED.updated_at
                """, Long.toString(updateId + 1), OffsetDateTime.now(ZoneOffset.UTC));
    }
}
