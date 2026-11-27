package com.careerspring.portal.service;

import com.careerspring.portal.exception.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.UUID;

@Service
public class ResumeStorageService {
    private final Path uploadDirectory;

    public ResumeStorageService(@Value("${app.uploads.directory}") String directory) {
        this.uploadDirectory = Path.of(directory).toAbsolutePath().normalize();
    }

    public String storePdf(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "A PDF resume is required.");
        }
        if (file.getSize() > 10L * 1024 * 1024) {
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "Resume must be 10 MB or smaller.");
        }
        String originalName = file.getOriginalFilename();
        if (originalName == null || !originalName.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Resume must be a PDF file.");
        }
        String contentType = file.getContentType();
        if (contentType != null && !contentType.equalsIgnoreCase("application/pdf")
                && !contentType.equalsIgnoreCase("application/octet-stream")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Resume must be a PDF file.");
        }
        String storageName = UUID.randomUUID() + ".pdf";
        Path destination = uploadDirectory.resolve(storageName).normalize();
        if (!destination.startsWith(uploadDirectory)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid resume filename.");
        }
        try {
            byte[] header;
            try (var input = file.getInputStream()) {
                header = input.readNBytes(5);
            }
            if (header.length != 5 || header[0] != '%' || header[1] != 'P'
                    || header[2] != 'D' || header[3] != 'F' || header[4] != '-') {
                throw new ApiException(HttpStatus.BAD_REQUEST, "The uploaded file is not a valid PDF.");
            }
            Files.createDirectories(uploadDirectory);
            file.transferTo(destination);
            return storageName;
        } catch (IOException exception) {
            try {
                Files.deleteIfExists(destination);
            } catch (IOException cleanupException) {
                exception.addSuppressed(cleanupException);
            }
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Resume could not be stored.");
        }
    }

    public Path locate(String storageName) {
        Path file = uploadDirectory.resolve(storageName).normalize();
        if (!file.startsWith(uploadDirectory) || !Files.isRegularFile(file) || !Files.isReadable(file)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Resume file not found.");
        }
        return file;
    }

    public void delete(String storageName) {
        try {
            Files.deleteIfExists(locate(storageName));
        } catch (ApiException exception) {
            if (exception.getStatus() != HttpStatus.NOT_FOUND) {
                throw exception;
            }
        } catch (IOException exception) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not remove the uploaded resume.");
        }
    }
}
