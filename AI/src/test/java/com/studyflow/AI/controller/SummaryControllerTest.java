package com.studyflow.AI.controller;

import com.studyflow.AI.dto.summary.SummaryResponse;
import com.studyflow.AI.service.SummaryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class SummaryControllerTest {

    @Mock
    private SummaryService service;

    @InjectMocks
    private SummaryController controller;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    @DisplayName("POST /materials/{id}/summaries: 201 com o resumo gerado")
    void generate_created() throws Exception {
        when(service.generate(5L)).thenReturn(new SummaryResponse(1L, 5L, "Resumo", null));

        mockMvc.perform(post("/materials/5/summaries"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.materialId").value(5))
                .andExpect(jsonPath("$.content").value("Resumo"));
    }

    @Test
    @DisplayName("GET /materials/{id}/summaries: 200 com a lista de resumos")
    void findAll_ok() throws Exception {
        when(service.findAll(5L)).thenReturn(List.of(
                new SummaryResponse(1L, 5L, "Resumo 1", null),
                new SummaryResponse(2L, 5L, "Resumo 2", null)));

        mockMvc.perform(get("/materials/5/summaries"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].content").value("Resumo 1"))
                .andExpect(jsonPath("$[1].content").value("Resumo 2"));
    }
}