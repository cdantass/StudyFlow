package com.studyflow.AI.controller;

import com.studyflow.AI.dto.subject.RegisterSubject;
import com.studyflow.AI.dto.subject.SubjectResponse;
import com.studyflow.AI.dto.subject.UpdateSubject;
import com.studyflow.AI.service.SubjectService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class SubjectControllerTest {

    @Mock
    private SubjectService service;

    @InjectMocks
    private SubjectController controller;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    @DisplayName("POST /users/{userId}/subjects: 201 com a disciplina criada")
    void register_created() throws Exception {
        when(service.register(1L, new RegisterSubject("Matemática")))
                .thenReturn(new SubjectResponse(10L, "Matemática", 1L));

        mockMvc.perform(post("/users/1/subjects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Matemática\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.title").value("Matemática"))
                .andExpect(jsonPath("$.userId").value(1));
    }

    @Test
    @DisplayName("POST /users/{userId}/subjects: 400 quando o título está em branco")
    void register_invalidBody() throws Exception {
        mockMvc.perform(post("/users/1/subjects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    @DisplayName("GET /users/{userId}/subjects: 200 com a lista")
    void findAll_ok() throws Exception {
        when(service.findAll(1L)).thenReturn(List.of(
                new SubjectResponse(10L, "Matemática", 1L),
                new SubjectResponse(11L, "Física", 1L)));

        mockMvc.perform(get("/users/1/subjects"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].title").value("Matemática"))
                .andExpect(jsonPath("$[1].title").value("Física"));
    }

    @Test
    @DisplayName("GET /users/{userId}/subjects/{subjectId}: 200 com a disciplina")
    void findById_ok() throws Exception {
        when(service.findById(1L, 10L)).thenReturn(new SubjectResponse(10L, "Matemática", 1L));

        mockMvc.perform(get("/users/1/subjects/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10));
    }

    @Test
    @DisplayName("PUT /users/{userId}/subjects/{subjectId}: 200 com a disciplina atualizada")
    void update_ok() throws Exception {
        when(service.update(1L, 10L, new UpdateSubject("Novo")))
                .thenReturn(new SubjectResponse(10L, "Novo", 1L));

        mockMvc.perform(put("/users/1/subjects/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Novo\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Novo"));
    }

    @Test
    @DisplayName("PUT /users/{userId}/subjects/{subjectId}: 400 quando o título está em branco")
    void update_invalidBody() throws Exception {
        mockMvc.perform(put("/users/1/subjects/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"  \"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    @DisplayName("DELETE /users/{userId}/subjects/{subjectId}: 204")
    void delete_noContent() throws Exception {
        mockMvc.perform(delete("/users/1/subjects/10"))
                .andExpect(status().isNoContent());

        verify(service).delete(1L, 10L);
    }
}