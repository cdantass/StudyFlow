package com.studyflow.AI.service;

import com.studyflow.AI.dto.summary.SummaryResponse;
import com.studyflow.AI.entity.StudyMaterial;
import com.studyflow.AI.entity.Subject;
import com.studyflow.AI.entity.Summary;
import com.studyflow.AI.infra.exception.NotFoundException;
import com.studyflow.AI.repository.StudyMaterialRepository;
import com.studyflow.AI.repository.SummaryRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SummaryServiceTest {

    @Mock
    private SummaryRepository summaryRepository;

    @Mock
    private StudyMaterialRepository studyMaterialRepository;

    @Mock
    private OllamaService ollamaService;

    @Mock
    private SubjectOwnershipService ownershipService;

    @InjectMocks
    private SummaryService service;

    private StudyMaterial material(Long id, String text) {
        return new StudyMaterial(id, new Subject(), "aula.pdf", "uploads/aula.pdf",
                "application/pdf", null, text, null);
    }

    @Test
    @DisplayName("generate: envia o texto extraído para a IA e salva o resumo")
    void generate_savesSummary() {
        StudyMaterial material = material(5L, "Texto longo da aula");
        when(studyMaterialRepository.findById(5L)).thenReturn(Optional.of(material));
        when(ollamaService.generateSummary("Texto longo da aula")).thenReturn("Resumo curto");

        SummaryResponse response = service.generate(5L);

        ArgumentCaptor<Summary> captor = ArgumentCaptor.forClass(Summary.class);
        verify(summaryRepository).save(captor.capture());

        assertThat(captor.getValue().getStudyMaterial()).isSameAs(material);
        assertThat(captor.getValue().getContent()).isEqualTo("Resumo curto");
        assertThat(captor.getValue().getCreatedAt()).isNotNull();

        assertThat(response.materialId()).isEqualTo(5L);
        assertThat(response.content()).isEqualTo("Resumo curto");
    }

    @Test
    @DisplayName("generate: lança NotFoundException e não chama a IA quando o material não existe")
    void generate_materialNotFound() {
        when(studyMaterialRepository.findById(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.generate(5L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Material not found");

        verifyNoInteractions(ollamaService);
        verify(summaryRepository, never()).save(any());
    }

    @Test
    @DisplayName("generate: propaga o erro da IA e não salva nada")
    void generate_ollamaFails() {
        when(studyMaterialRepository.findById(5L))
                .thenReturn(Optional.of(material(5L, "texto")));
        when(ollamaService.generateSummary("texto"))
                .thenThrow(new RuntimeException("Ollama indisponível"));

        assertThatThrownBy(() -> service.generate(5L))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Ollama indisponível");

        verify(summaryRepository, never()).save(any());
    }

    @Test
    @DisplayName("findAll: retorna os resumos do material")
    void findAll_returnsSummaries() {
        when(studyMaterialRepository.findById(5L)).thenReturn(Optional.of(material(5L, "texto")));
        StudyMaterial material = material(5L, "texto");
        LocalDateTime now = LocalDateTime.now();
        when(summaryRepository.findAllByStudyMaterialId(5L)).thenReturn(List.of(
                new Summary(1L, material, "Resumo 1", now),
                new Summary(2L, material, "Resumo 2", now)
        ));

        List<SummaryResponse> result = service.findAll(5L);

        assertThat(result).extracting(SummaryResponse::content).containsExactly("Resumo 1", "Resumo 2");
        assertThat(result).extracting(SummaryResponse::materialId).containsOnly(5L);
    }

    @Test
    @DisplayName("findAll: retorna lista vazia quando não há resumos")
    void findAll_empty() {
        when(studyMaterialRepository.findById(5L)).thenReturn(Optional.of(material(5L, "texto")));
        when(summaryRepository.findAllByStudyMaterialId(5L)).thenReturn(List.of());

        assertThat(service.findAll(5L)).isEmpty();
    }
}