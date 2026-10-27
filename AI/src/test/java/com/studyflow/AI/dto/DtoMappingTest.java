package com.studyflow.AI.dto;

import com.studyflow.AI.dto.StudyMaterials.MaterialResponse;
import com.studyflow.AI.dto.subject.SubjectResponse;
import com.studyflow.AI.dto.summary.SummaryResponse;
import com.studyflow.AI.dto.users.UserResponse;
import com.studyflow.AI.entity.StudyMaterial;
import com.studyflow.AI.entity.Subject;
import com.studyflow.AI.entity.Summary;
import com.studyflow.AI.entity.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class DtoMappingTest {

    private final User user = new User(1L, "Ana", "ana@email.com", "123456", true);
    private final Subject subject = new Subject(2L, user, "Matemática");
    private final LocalDateTime now = LocalDateTime.of(2026, 1, 1, 10, 0);

    @Test
    @DisplayName("UserResponse: não expõe a senha e copia os demais campos")
    void userResponse() {
        UserResponse response = new UserResponse(user);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.name()).isEqualTo("Ana");
        assertThat(response.email()).isEqualTo("ana@email.com");
        assertThat(response.active()).isTrue();
    }

    @Test
    @DisplayName("SubjectResponse: mapeia id, título e userId")
    void subjectResponse() {
        SubjectResponse response = new SubjectResponse(subject);

        assertThat(response.id()).isEqualTo(2L);
        assertThat(response.title()).isEqualTo("Matemática");
        assertThat(response.userId()).isEqualTo(1L);
    }

    @Test
    @DisplayName("MaterialResponse: mapeia todos os campos e o subjectId")
    void materialResponse() {
        StudyMaterial material = new StudyMaterial(
                5L, subject, "aula.pdf", "uploads/aula.pdf", "application/pdf", now, "texto", null);

        MaterialResponse response = new MaterialResponse(material);

        assertThat(response.id()).isEqualTo(5L);
        assertThat(response.subjectId()).isEqualTo(2L);
        assertThat(response.fileName()).isEqualTo("aula.pdf");
        assertThat(response.filePath()).isEqualTo("uploads/aula.pdf");
        assertThat(response.contentType()).isEqualTo("application/pdf");
        assertThat(response.uploadDate()).isEqualTo(now);
        assertThat(response.extractedText()).isEqualTo("texto");
    }

    @Test
    @DisplayName("SummaryResponse: mapeia id, materialId, conteúdo e data")
    void summaryResponse() {
        StudyMaterial material = new StudyMaterial(
                5L, subject, "aula.pdf", "uploads/aula.pdf", "application/pdf", now, "texto", null);
        Summary summary = new Summary(7L, material, "Resumo", now);

        SummaryResponse response = new SummaryResponse(summary);

        assertThat(response.id()).isEqualTo(7L);
        assertThat(response.materialId()).isEqualTo(5L);
        assertThat(response.content()).isEqualTo("Resumo");
        assertThat(response.createdAt()).isEqualTo(now);
    }
}