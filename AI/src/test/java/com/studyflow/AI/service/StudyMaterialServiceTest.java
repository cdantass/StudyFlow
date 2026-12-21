package com.studyflow.AI.service;

import com.studyflow.AI.dto.StudyMaterials.MaterialResponse;
import com.studyflow.AI.entity.StudyMaterial;
import com.studyflow.AI.entity.Subject;
import com.studyflow.AI.entity.User;
import com.studyflow.AI.infra.exception.NotFoundException;
import com.studyflow.AI.repository.StudyMaterialRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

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
class StudyMaterialServiceTest {

    @Mock
    private StudyMaterialRepository repository;

    @Mock
    private SubjectOwnershipService ownershipService;

    @Spy
    private PdfValidatorService pdfValidatorService = new PdfValidatorService();

    @Mock
    private FileStorageService fileStorageService;

    @Mock
    private PdfTextExtractorService pdfTextExtractorService;

    @Mock
    private MaterialChunkService materialChunkService;

    @InjectMocks
    private StudyMaterialService service;

    private Subject subject;

    @BeforeEach
    void setUp() {
        User user = new User(1L, "Ana", "ana@email.com", "123456", true);
        subject = new Subject(2L, user, "Matemática");
    }

    private StudyMaterial material(Long id) {
        return new StudyMaterial(id, subject, "aula.pdf", "uploads/x_aula.pdf",
                "application/pdf", null, "texto", null);
    }

    // ---------- register ----------

    @Test
    @DisplayName("register: PDF é salvo, tem o texto extraído e gera os chunks")
    void register_pdf_extractsText() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "aula.pdf", "application/pdf", "%PDF-conteudo".getBytes());
        when(ownershipService.validateOwner(2L)).thenReturn(subject);
        when(fileStorageService.save(file)).thenReturn("uploads/x_aula.pdf");
        when(pdfTextExtractorService.extractText("uploads/x_aula.pdf")).thenReturn("Texto do PDF");
        when(repository.save(any(StudyMaterial.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        MaterialResponse response = service.register(2L, file);

        ArgumentCaptor<StudyMaterial> captor = ArgumentCaptor.forClass(StudyMaterial.class);
        verify(repository).save(captor.capture());
        StudyMaterial saved = captor.getValue();

        assertThat(saved.getSubject()).isSameAs(subject);
        assertThat(saved.getFileName()).isEqualTo("aula.pdf");
        assertThat(saved.getFilePath()).isEqualTo("uploads/x_aula.pdf");
        assertThat(saved.getContentType()).isEqualTo("application/pdf");
        assertThat(saved.getExtractedText()).isEqualTo("Texto do PDF");
        assertThat(saved.getUploadDate()).isNotNull();

        verify(materialChunkService).createChunks(saved);

        assertThat(response.subjectId()).isEqualTo(2L);
        assertThat(response.fileName()).isEqualTo("aula.pdf");
        assertThat(response.extractedText()).isEqualTo("Texto do PDF");
    }

    @Test
    @DisplayName("register: rejeita arquivo sem assinatura de PDF antes de gravar em disco")
    void register_nonPdf_isRejected() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "notas.txt", "text/plain", "conteudo".getBytes());
        when(ownershipService.validateOwner(2L)).thenReturn(subject);

        assertThatThrownBy(() -> service.register(2L, file))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Only valid PDF files are allowed");

        verifyNoInteractions(fileStorageService, pdfTextExtractorService, materialChunkService);
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("register: apaga o arquivo quando o PDF não tem texto")
    void register_withoutText_removesFile() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "aula.pdf", "application/pdf", "%PDF-conteudo".getBytes());
        when(ownershipService.validateOwner(2L)).thenReturn(subject);
        when(fileStorageService.save(file)).thenReturn("uploads/x_aula.pdf");
        when(pdfTextExtractorService.extractText("uploads/x_aula.pdf")).thenReturn(" ");

        assertThatThrownBy(() -> service.register(2L, file))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The PDF contains no extractable text");

        verify(fileStorageService).delete("uploads/x_aula.pdf");
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("register: lança NotFoundException quando a disciplina não existe")
    void register_subjectNotFound() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "aula.pdf", "application/pdf", "%PDF-conteudo".getBytes());
        when(ownershipService.validateOwner(2L)).thenThrow(new NotFoundException("Subject not found"));

        assertThatThrownBy(() -> service.register(2L, file))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Subject not found");

        verifyNoInteractions(fileStorageService, pdfTextExtractorService, materialChunkService);
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("register: lança IllegalArgumentException quando o arquivo está vazio")
    void register_emptyFile() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "vazio.pdf", "application/pdf", new byte[0]);
        when(ownershipService.validateOwner(2L)).thenReturn(subject);

        assertThatThrownBy(() -> service.register(2L, file))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("File cannot be empty");

        verifyNoInteractions(fileStorageService, pdfTextExtractorService, materialChunkService);
        verify(repository, never()).save(any());
    }

    // ---------- findById ----------

    @Test
    @DisplayName("findById: retorna o material da disciplina")
    void findById_returnsMaterial() {
        when(ownershipService.validateOwner(2L)).thenReturn(subject);
        when(repository.findByIdAndSubjectId(5L, 2L)).thenReturn(Optional.of(material(5L)));

        MaterialResponse response = service.findById(2L, 5L);

        assertThat(response.id()).isEqualTo(5L);
        assertThat(response.subjectId()).isEqualTo(2L);
    }

    @Test
    @DisplayName("findById: lança NotFoundException quando a disciplina não existe")
    void findById_subjectNotFound() {
        when(ownershipService.validateOwner(2L)).thenThrow(new NotFoundException("Subject not found"));

        assertThatThrownBy(() -> service.findById(2L, 5L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Subject not found");

        verifyNoInteractions(repository);
    }

    @Test
    @DisplayName("findById: lança NotFoundException quando o material não existe")
    void findById_materialNotFound() {
        when(ownershipService.validateOwner(2L)).thenReturn(subject);
        when(repository.findByIdAndSubjectId(5L, 2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(2L, 5L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Material not found");
    }

    // ---------- findAll ----------

    @Test
    @DisplayName("findAll: lista os materiais da disciplina")
    void findAll_returnsMaterials() {
        when(ownershipService.validateOwner(2L)).thenReturn(subject);
        when(repository.findAllBySubjectId(2L)).thenReturn(List.of(material(5L), material(6L)));

        List<MaterialResponse> result = service.findAll(2L);

        assertThat(result).extracting(MaterialResponse::id).containsExactly(5L, 6L);
    }

    @Test
    @DisplayName("findAll: lança NotFoundException quando a disciplina não existe")
    void findAll_subjectNotFound() {
        when(ownershipService.validateOwner(2L)).thenThrow(new NotFoundException("Subject not found"));

        assertThatThrownBy(() -> service.findAll(2L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Subject not found");

        verifyNoInteractions(repository);
    }

    // ---------- delete ----------

    @Test
    @DisplayName("delete: remove o material e o arquivo físico")
    void delete_removesMaterial() {
        StudyMaterial material = material(5L);
        when(ownershipService.validateOwner(2L)).thenReturn(subject);
        when(repository.findByIdAndSubjectId(5L, 2L)).thenReturn(Optional.of(material));

        service.delete(2L, 5L);

        verify(repository).delete(material);
        verify(fileStorageService).delete("uploads/x_aula.pdf");
    }

    @Test
    @DisplayName("delete: lança NotFoundException quando a disciplina não existe")
    void delete_subjectNotFound() {
        when(ownershipService.validateOwner(2L)).thenThrow(new NotFoundException("Subject not found"));

        assertThatThrownBy(() -> service.delete(2L, 5L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Subject not found");

        verifyNoInteractions(repository);
    }

    @Test
    @DisplayName("delete: lança NotFoundException quando o material não existe")
    void delete_materialNotFound() {
        when(ownershipService.validateOwner(2L)).thenReturn(subject);
        when(repository.findByIdAndSubjectId(5L, 2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(2L, 5L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Material not found");

        verify(repository, never()).delete(any(StudyMaterial.class));
        verifyNoInteractions(fileStorageService);
    }
}