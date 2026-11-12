package com.studyflow.AI.service;

import com.studyflow.AI.infra.exception.PdfTooLargeException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.io.IOUtils;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;

@Service
public class PdfTextExtractorService {

    private static final int MAX_PAGES = 300;
    private static final int MAX_CHARS = 2_000_000;

    public String extractText(String filePath) {

        try (PDDocument document = Loader.loadPDF(
                new File(filePath),
                "",
                null,
                null,
                IOUtils.createTempFileOnlyStreamCache())) {

            if (document.isEncrypted()) {
                throw new IllegalArgumentException("Encrypted PDFs are not supported");
            }

            if (document.getNumberOfPages() > MAX_PAGES) {
                throw new IllegalArgumentException(
                        "PDF has too many pages (maximum " + MAX_PAGES + ")");
            }

            String text = new PDFTextStripper().getText(document);

            if (text.length() > MAX_CHARS) {
                throw new IllegalArgumentException("PDF text is too large to process");
            }

            return text;

        } catch (IOException exception) {
            throw new RuntimeException("Error extracting PDF text", exception);
        }
    }
}