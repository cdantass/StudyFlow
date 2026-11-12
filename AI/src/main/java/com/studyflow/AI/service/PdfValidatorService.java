package com.studyflow.AI.service;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;

@Service
public class PdfValidatorService {

    private static final byte[] PDF_SIGNATURE = {
            '%', 'P', 'D', 'F'
    };

    public void validate(
            MultipartFile file
    ) {

        if (file == null || file.isEmpty()) {

            throw new IllegalArgumentException(
                    "File cannot be empty"
            );
        }

        try (

                InputStream inputStream =
                        file.getInputStream()

        ) {

            byte[] header =
                    inputStream.readNBytes(4);

            if (header.length < 4) {

                throw new IllegalArgumentException(
                        "Invalid PDF file"
                );
            }

            for (int i = 0; i < PDF_SIGNATURE.length; i++) {

                if (header[i] != PDF_SIGNATURE[i]) {

                    throw new IllegalArgumentException(
                            "Only valid PDF files are allowed"
                    );
                }
            }

        } catch (IOException exception) {

            throw new IllegalArgumentException(
                    "Could not read uploaded file",
                    exception
            );
        }
    }
}
