package com.studyflow.AI.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import java.util.regex.Pattern;

@Slf4j
@Service
public class FileStorageService {

    private static final Pattern UNSAFE_CHARS = Pattern.compile("[^a-zA-Z0-9._-]");
    private static final int MAX_NAME_LENGTH = 100;

    private final Path uploadPath = Paths.get("uploads");

    public String save(MultipartFile file) {
        try {
            Files.createDirectories(uploadPath);

            String fileName = UUID.randomUUID() + "_" + sanitize(file.getOriginalFilename());

            Path destination = uploadPath
                    .resolve(fileName)
                    .normalize();

            if (!destination.toAbsolutePath().startsWith(uploadPath.toAbsolutePath())) {
                throw new IllegalArgumentException("Invalid file name");
            }

            Files.copy(file.getInputStream(), destination, StandardCopyOption.REPLACE_EXISTING);

            return destination.toString();
        } catch (IOException exception) {
            throw new RuntimeException("Error saving file", exception);
        }
    }

    public void delete(String filePath) {
        if (filePath == null || filePath.isBlank()) {
            return;
        }

        try {
            Path path = Paths.get(filePath).toAbsolutePath().normalize();

            if (path.startsWith(uploadPath.toAbsolutePath())) {
                Files.deleteIfExists(path);
            }
        } catch (IOException | RuntimeException exception) {
            log.warn("Could not delete file {}", filePath, exception);
        }
    }

    private String sanitize(String originalName) {

        if (originalName == null || originalName.isBlank()) {
            return "file";
        }

        String name = originalName.substring(
                Math.max(originalName.lastIndexOf('/'), originalName.lastIndexOf('\\')) + 1
        );

        name = UNSAFE_CHARS.matcher(name).replaceAll("_");

        if (name.length() > MAX_NAME_LENGTH) {
            name = name.substring(name.length() - MAX_NAME_LENGTH);
        }

        return name.isBlank() ? "file" : name;
    }
}