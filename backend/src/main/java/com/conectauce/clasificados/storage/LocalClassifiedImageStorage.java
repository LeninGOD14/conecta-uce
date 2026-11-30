package com.conectauce.clasificados.storage;

import com.conectauce.common.error.BadRequestException;
import com.conectauce.common.error.ResourceNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class LocalClassifiedImageStorage implements ClassifiedImageStorage {

    public static final long MAX_FILE_SIZE_BYTES = 5L * 1024 * 1024;

    private static final Map<String, String> ALLOWED_CONTENT_TYPES = Map.of(
            "image/jpeg", ".jpg",
            "image/png", ".png",
            "image/webp", ".webp");

    private final Path rootDir;

    public LocalClassifiedImageStorage(
            @Value("${app.storage.classifieds-dir:./uploads/clasificados}") String storageDir) {
        this.rootDir = Path.of(storageDir).toAbsolutePath().normalize();
    }

    @Override
    public StoredImage store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Debes seleccionar una imagen válida.");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new BadRequestException("La imagen no puede superar los 5 MB.");
        }

        String contentType = file.getContentType();
        String extension = contentType == null ? null : ALLOWED_CONTENT_TYPES.get(contentType.toLowerCase());
        if (extension == null) {
            throw new BadRequestException("Formato de imagen no soportado. Usa JPG, PNG o WebP.");
        }

        String storageKey = UUID.randomUUID() + extension;
        Path destination = resolveSafePath(storageKey);

        try {
            Files.createDirectories(rootDir);
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, destination, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            throw new IllegalStateException("No se pudo guardar la imagen en el almacenamiento local.", ex);
        }

        String originalFilename = sanitizeOriginalFilename(file.getOriginalFilename());
        return new StoredImage(storageKey, originalFilename, contentType.toLowerCase(), file.getSize());
    }

    @Override
    public Resource loadAsResource(String storageKey) {
        Path filePath = resolveSafePath(storageKey);
        try {
            Resource resource = new UrlResource(filePath.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new ResourceNotFoundException("La imagen solicitada no está disponible.");
            }
            return resource;
        } catch (MalformedURLException ex) {
            throw new ResourceNotFoundException("La imagen solicitada no es válida.");
        }
    }

    @Override
    public void deleteQuietly(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) {
            return;
        }
        try {
            Path filePath = resolveSafePath(storageKey);
            Files.deleteIfExists(filePath);
        } catch (RuntimeException | IOException ignored) {
            // Limpieza best-effort: no bloquea la eliminación de la publicación.
        }
    }

    private Path resolveSafePath(String storageKey) {
        Path resolved = rootDir.resolve(storageKey).normalize();
        if (!resolved.startsWith(rootDir)) {
            throw new BadRequestException("Nombre de archivo inválido.");
        }
        return resolved;
    }

    private String sanitizeOriginalFilename(String filename) {
        if (filename == null || filename.isBlank()) {
            return null;
        }
        String base = Path.of(filename).getFileName().toString();
        return base.length() > 255 ? base.substring(0, 255) : base;
    }
}
