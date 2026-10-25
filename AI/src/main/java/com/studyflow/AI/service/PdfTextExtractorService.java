package com.studyflow.AI.service;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;

@Service
public class PdfTextExtractorService {

    public String extractText(String filePath) {

        try (PDDocument document =
                     Loader.loadPDF(new File(filePath))) {

            PDFTextStripper stripper =
                    new PDFTextStripper();

            return stripper.getText(document);

        } catch (IOException exception) {

            throw new RuntimeException(
                    "Error extracting PDF text",
                    exception
            );
        }
    }
}