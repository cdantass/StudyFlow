package com.studyflow.AI.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FileStorageServiceTest {

    private final FileStorageService service = new FileStorageService();
    private final List<Path> createdFiles = new ArrayList<>();

    @AfterEach
    void cleanUp() throws IOException {
        for (Path path : createdFiles) {
            Files.deleteIfExists(path);
        }
    }

    private String save(MultipartFile file) {
        String path = service.save(file);
        createdFiles.add(Paths.get(path));
        return path;
    }

    @Test
    @DisplayName("save: grava o arquivo em disco com o mesmo conteúdo")
    void save_writesFileToDisk() throws IOException {
        MockMultipartFile file = new MockMultipartFile(
                "file", "relatorio.txt", "text/plain", "conteudo".getBytes(StandardCharsets.UTF_8));

        String path = save(file);

        assertThat(Files.exists(Paths.get(path))).isTrue();
        assertThat(Files.readString(Paths.get(path))).isEqualTo("conteudo");
    }

    @Test
    @DisplayName("save: salva dentro da pasta 'uploads' e preserva o nome original após o UUID")
    void save_pathFormat() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "relatorio.txt", "text/plain", "x".getBytes());

        String path = save(file);

        Path saved = Paths.get(path);
        assertThat(saved.getParent()).isEqualTo(Paths.get("uploads"));
        assertThat(saved.getFileName().toString()).endsWith("_relatorio.txt");
        assertThat(saved.getFileName().toString().length()).isGreaterThan("_relatorio.txt".length());
    }

    @Test
    @DisplayName("save: dois uploads com o mesmo nome geram arquivos diferentes")
    void save_sameNameDoesNotOverwrite() throws IOException {
        MockMultipartFile first = new MockMultipartFile("file", "a.txt", "text/plain", "um".getBytes());
        MockMultipartFile second = new MockMultipartFile("file", "a.txt", "text/plain", "dois".getBytes());

        String path1 = save(first);
        String path2 = save(second);

        assertThat(path1).isNotEqualTo(path2);
        assertThat(Files.readString(Paths.get(path1))).isEqualTo("um");
        assertThat(Files.readString(Paths.get(path2))).isEqualTo("dois");
    }

    @Test
    @DisplayName("save: encapsula IOException em RuntimeException")
    void save_ioExceptionBecomesRuntimeException() throws IOException {
        MultipartFile file = mock(MultipartFile.class);
        when(file.getOriginalFilename()).thenReturn("quebrado.txt");
        when(file.getInputStream()).thenThrow(new IOException("falha de leitura"));

        assertThatThrownBy(() -> service.save(file))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Error saving file")
                .hasCauseInstanceOf(IOException.class);
    }
}