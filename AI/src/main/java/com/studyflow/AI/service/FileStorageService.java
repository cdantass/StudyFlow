package com.studyflow.AI.service;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Service
public class FileStorageService {

    private final Path uploadPath = Paths.get("uploads");

    public String save(MultipartFile file){
        try{
            Files.createDirectories(uploadPath);

            String originalFilename = file.getOriginalFilename();

            String fileName = UUID.randomUUID() + "_" + originalFilename;

            Path destination = uploadPath
                    .resolve(fileName)
                    .normalize();

            Files.copy(file.getInputStream(), destination, StandardCopyOption.REPLACE_EXISTING);

            return destination.toString();
        } catch (IOException exception){
            throw new RuntimeException("Error saving file", exception);
        }
    }
}
