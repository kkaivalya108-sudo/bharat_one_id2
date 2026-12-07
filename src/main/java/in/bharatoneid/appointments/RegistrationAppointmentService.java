package in.bharatoneid.appointments;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Local sample appointment inventory and Telegram-chat booking operations. */
@Service
public class RegistrationAppointmentService {

    private static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");
    private static final DateTimeFormatter DISPLAY_TIME = DateTimeFormatter
            .ofPattern("EEE, d MMM yyyy 'at' h:mm a 'IST'", Locale.ENGLISH).withZone(INDIA);

    private final JdbcTemplate jdbc;

    public RegistrationAppointmentService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public List<AvailableSlot> availableSlots() {
        return jdbc.query("""
                SELECT slot.slot_code, slot.center_name, slot.starts_at, slot.capacity,
                       slot.capacity - COUNT(booking.id) AS spaces_left
                FROM registration_appointment_slots slot
                LEFT JOIN registration_appointments booking
                    ON booking.slot_code = slot.slot_code AND booking.status = 'BOOKED'
                WHERE slot.booking_open = TRUE AND slot.starts_at > now()
                GROUP BY slot.slot_code, slot.center_name, slot.starts_at, slot.capacity
                HAVING slot.capacity - COUNT(booking.id) > 0
                ORDER BY slot.starts_at
                LIMIT 12
                """, (rs, row) -> new AvailableSlot(rs.getString("slot_code"), rs.getString("center_name"),
                        rs.getTimestamp("starts_at").toInstant(), rs.getInt("spaces_left"), rs.getInt("capacity")));
    }

    @Transactional
    public BookingResult book(String slotCode, String chatId) {
        if (slotCode == null || chatId == null || slotCode.length() > 12 || chatId.length() > 32) {
            return BookingResult.invalid();
        }
        jdbc.query("SELECT pg_advisory_xact_lock(hashtext(?))", (RowCallbackHandler) rs -> rs.getObject(1), chatId);
        Booking existing = findActiveBooking(chatId);
        if (existing != null) {
            return BookingResult.alreadyBooked(existing);
        }

        List<AvailableSlot> slots = jdbc.query("""
                SELECT slot_code, center_name, starts_at, capacity
                FROM registration_appointment_slots
                WHERE slot_code = ? AND booking_open = TRUE AND starts_at > now()
                FOR UPDATE
                """, (rs, row) -> new AvailableSlot(rs.getString("slot_code"), rs.getString("center_name"),
                        rs.getTimestamp("starts_at").toInstant(), rs.getInt("capacity"), rs.getInt("capacity")), slotCode);
        if (slots.isEmpty()) {
            return BookingResult.unavailable();
        }
        AvailableSlot slot = slots.get(0);
        Integer count = jdbc.queryForObject("""
                SELECT COUNT(*) FROM registration_appointments
                WHERE slot_code = ? AND status = 'BOOKED'
                """, Integer.class, slotCode);
        if (count == null || count >= slot.capacity()) {
            return BookingResult.full();
        }

        String reference = "BOI-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12)
                .toUpperCase(Locale.ROOT);
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        OffsetDateTime expiry = OffsetDateTime.ofInstant(
                slot.startsAt().plusSeconds(30L * 24 * 60 * 60), ZoneOffset.UTC);
        jdbc.update("""
                INSERT INTO registration_appointments
                    (id, slot_code, booking_reference, telegram_chat_id, status, created_at, expires_at)
                VALUES (?, ?, ?, ?, 'BOOKED', ?, ?)
                """, UUID.randomUUID(), slotCode, reference, chatId, now, expiry);
        return BookingResult.booked(new Booking(reference, slot.slotCode(), slot.centerName(), slot.startsAt()));
    }

    @Transactional(readOnly = true)
    public Booking findActiveBooking(String chatId) {
        List<Booking> bookings = jdbc.query("""
                SELECT booking.booking_reference, slot.slot_code, slot.center_name, slot.starts_at
                FROM registration_appointments booking
                JOIN registration_appointment_slots slot USING (slot_code)
                WHERE booking.telegram_chat_id = ? AND booking.status = 'BOOKED'
                ORDER BY slot.starts_at LIMIT 1
                """, (rs, row) -> new Booking(rs.getString("booking_reference"), rs.getString("slot_code"),
                        rs.getString("center_name"), rs.getTimestamp("starts_at").toInstant()), chatId);
        return bookings.isEmpty() ? null : bookings.get(0);
    }

    @Transactional
    public boolean cancel(String chatId) {
        jdbc.query("SELECT pg_advisory_xact_lock(hashtext(?))", (RowCallbackHandler) rs -> rs.getObject(1), chatId);
        int changed = jdbc.update("""
                UPDATE registration_appointments
                SET status = 'CANCELLED', telegram_chat_id = NULL
                WHERE telegram_chat_id = ? AND status = 'BOOKED'
                """, chatId);
        return changed == 1;
    }

    @Transactional
    public void purgeExpiredBookings() {
        jdbc.update("DELETE FROM registration_appointments WHERE expires_at < now()");
    }

    public String describe(AvailableSlot slot) {
        return slot.slotCode() + " — " + slot.centerName() + " — " + DISPLAY_TIME.format(slot.startsAt())
                + " (" + slot.spacesLeft() + " spaces)";
    }

    public String describe(Booking booking) {
        return booking.centerName() + " — " + DISPLAY_TIME.format(booking.startsAt())
                + "\nBooking reference: " + booking.reference();
    }

    public record AvailableSlot(String slotCode, String centerName, Instant startsAt, int spacesLeft, int capacity) {
    }

    public record Booking(String reference, String slotCode, String centerName, Instant startsAt) {
    }

    public record BookingResult(Outcome outcome, Booking booking) {
        static BookingResult booked(Booking booking) { return new BookingResult(Outcome.BOOKED, booking); }
        static BookingResult alreadyBooked(Booking booking) { return new BookingResult(Outcome.ALREADY_BOOKED, booking); }
        static BookingResult unavailable() { return new BookingResult(Outcome.UNAVAILABLE, null); }
        static BookingResult full() { return new BookingResult(Outcome.FULL, null); }
        static BookingResult invalid() { return new BookingResult(Outcome.INVALID, null); }
    }

    public enum Outcome { BOOKED, ALREADY_BOOKED, UNAVAILABLE, FULL, INVALID }
}
