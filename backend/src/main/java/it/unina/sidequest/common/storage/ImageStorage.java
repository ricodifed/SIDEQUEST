package it.unina.sidequest.common.storage;

import it.unina.sidequest.common.api.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Salva le immagini delle prove sul volume dei dati (non nella cartella pubblica del
 * front-end). Il nome del file lo genera il server: il nome scelto dal client non entra
 * mai nel percorso, quindi niente path traversal. Le immagini si leggono solo attraverso
 * un endpoint che controlla i permessi.
 */
@Service
public class ImageStorage {

    private static final Logger log = LoggerFactory.getLogger(ImageStorage.class);
    private static final Pattern STORED_NAME = Pattern.compile("^[0-9a-f-]{36}\\.(png|jpg|webp)$");

    private final Path directory;
    private final long maxBytes;

    public ImageStorage(@Value("${sidequest.uploads.dir}") String directory,
                        @Value("${sidequest.uploads.max-bytes:5242880}") long maxBytes) {
        this.directory = Path.of(directory).toAbsolutePath().normalize();
        this.maxBytes = maxBytes;
        try {
            Files.createDirectories(this.directory);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot create uploads directory " + this.directory, e);
        }
    }

    /** Valida e salva; restituisce il nome generato da conservare nel database. */
    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_IMAGE", "Il file e' vuoto");
        }
        if (file.getSize() > maxBytes) {
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "FILE_TOO_LARGE",
                    "L'immagine supera " + (maxBytes / (1024 * 1024)) + " MB");
        }
        try (InputStream in = file.getInputStream()) {
            byte[] header = Arrays.copyOf(in.readNBytes(12), 12);
            ImageType type = ImageType.detect(header, file.getContentType()).orElseThrow(() ->
                    new ApiException(HttpStatus.BAD_REQUEST, "INVALID_IMAGE",
                            "Sono accettate solo immagini PNG, JPEG o WebP"));
            String name = UUID.randomUUID() + "." + type.extension();
            file.transferTo(resolve(name));
            return name;
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot store uploaded image", e);
        }
    }

    public Path resolve(String storedName) {
        if (storedName == null || !STORED_NAME.matcher(storedName).matches()) {
            throw ApiException.notFound("Immagine non trovata");
        }
        return directory.resolve(storedName);
    }

    public byte[] read(String storedName) {
        try {
            return Files.readAllBytes(resolve(storedName));
        } catch (IOException e) {
            throw ApiException.notFound("Immagine non trovata");
        }
    }

    /** Usato per non lasciare file orfani quando l'invio della prova fallisce. */
    public void deleteQuietly(String storedName) {
        if (storedName == null) {
            return;
        }
        try {
            Files.deleteIfExists(resolve(storedName));
        } catch (IOException | ApiException e) {
            log.warn("Cannot delete image {}", storedName);
        }
    }
}
