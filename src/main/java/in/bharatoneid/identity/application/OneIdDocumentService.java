package in.bharatoneid.identity.application;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Iterator;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OneIdDocumentService {
    public static final long MAX_FILE_BYTES = 5L * 1024 * 1024;
    public static final Set<String> CATEGORIES = Set.of("IDENTITY_CARD", "TAX_CARD", "CASTE_CERTIFICATE", "INCOME_CERTIFICATE", "OTHER");
    private final JdbcTemplate jdbc;

    public OneIdDocumentService(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Transactional(readOnly = true)
    public List<DocumentSummary> list(UUID personId) {
        return jdbc.query("SELECT id, category, display_name, mime_type, uploaded_at FROM oneid_documents WHERE person_id = ? ORDER BY uploaded_at DESC",
                (rs, row) -> new DocumentSummary(rs.getObject("id", UUID.class), rs.getString("category"),
                        rs.getString("display_name"), rs.getString("mime_type"), rs.getTimestamp("uploaded_at").toInstant()), personId);
    }

    @Transactional
    public DocumentSummary upload(UUID personId, String category, String displayName, MultipartFile file) {
        String safeCategory = category == null ? "" : category.strip().toUpperCase(Locale.ROOT);
        if (!CATEGORIES.contains(safeCategory)) throw bad("Choose a listed sample document type");
        String safeName = displayName == null || displayName.isBlank()
                ? safeCategory.replace('_', ' ') : displayName.strip();
        if (safeName.length() > 100) throw bad("Document name must be 100 characters or fewer");
        if (file == null || file.isEmpty() || file.getSize() > MAX_FILE_BYTES) throw bad("Choose an image up to 5 MB");
        String contentType = file.getContentType();
        if (!"image/png".equals(contentType) && !"image/jpeg".equals(contentType)) throw bad("Upload a PNG or JPEG image");
        byte[] bytes;
        try { bytes = file.getBytes(); }
        catch (IOException e) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The image could not be read"); }
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            if (input == null) throw bad("The uploaded file is not a readable image");
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            boolean pngSignature = bytes.length >= 8 && (bytes[0] & 0xff) == 0x89 && bytes[1] == 0x50 && bytes[2] == 0x4e && bytes[3] == 0x47;
            boolean jpegSignature = bytes.length >= 3 && (bytes[0] & 0xff) == 0xff && (bytes[1] & 0xff) == 0xd8 && (bytes[2] & 0xff) == 0xff;
            if (!readers.hasNext() || !("image/png".equals(contentType) && pngSignature || "image/jpeg".equals(contentType) && jpegSignature)) throw bad("Use a valid PNG or JPEG image");
            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                int width = reader.getWidth(0), height = reader.getHeight(0);
                if (width < 1 || height < 1 || width > 4096 || height > 4096 || (long) width * height > 16_000_000L) throw bad("Use an image no larger than 4096 × 4096 pixels");
                reader.read(0);
            } finally { reader.dispose(); }
        } catch (IOException e) { throw bad("The uploaded file is not a readable PNG or JPEG image"); }
        Long count = jdbc.queryForObject("SELECT COUNT(*) FROM oneid_documents WHERE person_id = ?", Long.class, personId);
        if (count != null && count >= 10) throw new ResponseStatusException(HttpStatus.CONFLICT, "A profile can have up to 10 sample images");
        UUID id = UUID.randomUUID();
        Instant now = Instant.now();
        jdbc.update("INSERT INTO oneid_documents (id, person_id, category, display_name, mime_type, image_bytes, uploaded_at) VALUES (?, ?, ?, ?, ?, ?, ?)",
                id, personId, safeCategory, safeName, contentType, bytes,
                OffsetDateTime.ofInstant(now, ZoneOffset.UTC));
        return new DocumentSummary(id, safeCategory, safeName, contentType, now);
    }

    @Transactional(readOnly = true)
    public StoredImage image(UUID personId, UUID id) {
        return jdbc.query("SELECT mime_type, image_bytes FROM oneid_documents WHERE id = ? AND person_id = ?",
                rs -> rs.next() ? new StoredImage(rs.getString("mime_type"), rs.getBytes("image_bytes")) : null, id, personId);
    }

    @Transactional
    public void delete(UUID personId, UUID id) {
        int rows = jdbc.update("DELETE FROM oneid_documents WHERE id = ? AND person_id = ?", id, personId);
        if (rows == 0) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Sample image was not found");
    }

    private static ResponseStatusException bad(String message) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, message); }
    public record DocumentSummary(UUID id, String category, String displayName, String mimeType, Instant uploadedAt) { }
    public record StoredImage(String mimeType, byte[] bytes) { }
}
