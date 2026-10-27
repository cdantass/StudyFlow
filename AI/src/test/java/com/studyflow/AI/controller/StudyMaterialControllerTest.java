package com.studyflow.AI.controller;

import com.studyflow.AI.dto.StudyMaterials.MaterialResponse;
import com.studyflow.AI.service.StudyMaterialService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class StudyMaterialControllerTest {

    private static final String BASE = "/users/1/subjects/2/materials";

    @Mock
    private StudyMaterialService service;

    @InjectMocks
    private StudyMaterialController controller;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    private MaterialResponse response(Long id) {
        return new MaterialResponse(id, 2L, "aula.pdf", "uploads/aula.pdf",
                "application/pdf", null, "texto");
    }

    @Test
    @DisplayName("POST materials: 201 ao enviar um arquivo")
    void register_created() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "aula.pdf", "application/pdf", "conteudo".getBytes());
        when(service.register(eq(1L), eq(2L), any(MultipartFile.class))).thenReturn(response(5L));

        mockMvc.perform(multipart(BASE).file(file))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.subjectId").value(2))
                .andExpect(jsonPath("$.fileName").value("aula.pdf"));
    }

    @Test
    @DisplayName("POST materials: 400 quando o parâmetro 'file' não é enviado")
    void register_missingFile() throws Exception {
        mockMvc.perform(multipart(BASE))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    @DisplayName("GET materials: 200 com a lista")
    void findAll_ok() throws Exception {
        when(service.findAll(1L, 2L)).thenReturn(List.of(response(5L), response(6L)));

        mockMvc.perform(get(BASE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(5))
                .andExpect(jsonPath("$[1].id").value(6));
    }

    @Test
    @DisplayName("GET materials/{id}: 200 com o material")
    void findById_ok() throws Exception {
        when(service.findById(1L, 2L, 5L)).thenReturn(response(5L));

        mockMvc.perform(get(BASE + "/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5));
    }

    @Test
    @DisplayName("DELETE materials/{id}: 204")
    void delete_noContent() throws Exception {
        mockMvc.perform(delete(BASE + "/5"))
                .andExpect(status().isNoContent());

        verify(service).delete(1L, 2L, 5L);
    }
}