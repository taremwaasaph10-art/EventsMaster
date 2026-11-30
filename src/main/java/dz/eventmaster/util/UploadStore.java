package dz.eventmaster.util;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Stores uploaded event images on disk, outside the deployed application so
 * they survive a redeploy. Default folder: ~/EventMasterDZ-uploads
 * (override with the JVM option -Deventmaster.uploads=/some/folder).
 */
public final class UploadStore {

    public static final long MAX_BYTES = 2L * 1024 * 1024;

    private static final Pattern SAFE_NAME = Pattern.compile("^[a-f0-9-]{36}\\.(jpg|png|webp)$");

    private UploadStore() {
    }

    public static Path dir() throws IOException {
        String configured = System.getProperty("eventmaster.uploads");
        Path dir = configured != null && !configured.isBlank()
            ? Path.of(configured)
            : Path.of(System.getProperty("user.home"), "EventMasterDZ-uploads");
        Files.createDirectories(dir);
        return dir;
    }

    /**
     * Detects the image type from the first bytes of the file.
     * @return "jpg", "png" or "webp", or null when the file is not a supported image
     */
    public static String detectType(byte[] head) {
        if (head.length >= 3 && (head[0] & 0xFF) == 0xFF && (head[1] & 0xFF) == 0xD8 && (head[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        if (head.length >= 8 && (head[0] & 0xFF) == 0x89 && head[1] == 'P' && head[2] == 'N' && head[3] == 'G') {
            return "png";
        }
        if (head.length >= 12 && head[0] == 'R' && head[1] == 'I' && head[2] == 'F' && head[3] == 'F'
                && head[8] == 'W' && head[9] == 'E' && head[10] == 'B' && head[11] == 'P') {
            return "webp";
        }
        return null;
    }

    /** Saves the stream under a new random name and returns that file name. */
    public static String save(InputStream in, String extension) throws IOException {
        String name = UUID.randomUUID() + "." + extension;
        Files.copy(in, dir().resolve(name), StandardCopyOption.REPLACE_EXISTING);
        return name;
    }

    /** The stored file for this name, or null when the name is invalid or the file is missing. */
    public static Path resolve(String name) throws IOException {
        if (name == null || !SAFE_NAME.matcher(name).matches()) {
            return null;
        }
        Path file = dir().resolve(name);
        return Files.isRegularFile(file) ? file : null;
    }

    public static void delete(String name) {
        try {
            Path file = resolve(name);
            if (file != null) {
                Files.deleteIfExists(file);
            }
        } catch (IOException e) {
            // A leftover image file is harmless; nothing else to do.
        }
    }

    public static String contentType(String name) {
        if (name.endsWith(".png")) {
            return "image/png";
        }
        if (name.endsWith(".webp")) {
            return "image/webp";
        }
        return "image/jpeg";
    }
}
