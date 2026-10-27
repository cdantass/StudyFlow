package com.studyflow.AI.service;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PdfTextExtractorServiceTest {

    private final PdfTextExtractorService service = new PdfTextExtractorService();

    @TempDir
    Path tempDir;

    private Path createPdf(String name, String... lines) throws IOException {
        Path file = tempDir.resolve(name);
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage();
            document.addPage(page);
            try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                content.beginText();
                content.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                content.setLeading(14.5f);
                content.newLineAtOffset(50, 700);
                for (String line : lines) {
                    content.showText(line);
                    content.newLine();
                }
                content.endText();
            }
            document.save(file.toFile());
        }
        return file;
    }

    @Test
    @DisplayName("extractText: extrai o texto de um PDF válido")
    void extractText_validPdf() throws IOException {
        Path pdf = createPdf("aula.pdf", "Hello StudyFlow", "Second line");

        String text = service.extractText(pdf.toString());

        assertThat(text).contains("Hello StudyFlow").contains("Second line");
    }

    @Test
    @DisplayName("extractText: PDF sem texto retorna string em branco")
    void extractText_blankPdf() throws IOException {
        Path file = tempDir.resolve("vazio.pdf");
        try (PDDocument document = new PDDocument()) {
            document.addPage(new PDPage());
            document.save(file.toFile());
        }

        assertThat(service.extractText(file.toString())).isBlank();
    }

    @Test
    @DisplayName("extractText: lança RuntimeException quando o arquivo não existe")
    void extractText_fileNotFound() {
        String missing = tempDir.resolve("nao-existe.pdf").toString();

        assertThatThrownBy(() -> service.extractText(missing))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Error extracting PDF text")
                .hasCauseInstanceOf(IOException.class);
    }

    @Test
    @DisplayName("extractText: lança RuntimeException quando o arquivo não é um PDF")
    void extractText_invalidPdf() throws IOException {
        Path notPdf = tempDir.resolve("falso.pdf");
        Files.writeString(notPdf, "isto não é um pdf");

        assertThatThrownBy(() -> service.extractText(notPdf.toString()))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Error extracting PDF text");
    }
}