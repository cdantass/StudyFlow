package com.studyflow.AI.controller;

import com.studyflow.AI.dto.chat.ChatMessageResponse;
import com.studyflow.AI.dto.chat.SendMessageRequest;
import com.studyflow.AI.service.ChatService;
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

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ChatControllerTest {

    @Mock
    private ChatService service;

    @InjectMocks
    private ChatController controller;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    @DisplayName("POST /chat/{sessionId}/messages: 200 com a resposta do assistente")
    void sendMessage_ok() throws Exception {
        when(service.sendMessage(1L, new SendMessageRequest("Oi")))
                .thenReturn(new ChatMessageResponse(10L, "ASSISTANT", "Olá!"));

        mockMvc.perform(post("/chat/1/messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"Oi\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.role").value("ASSISTANT"))
                .andExpect(jsonPath("$.content").value("Olá!"));
    }

    @Test
    @DisplayName("POST /chat/{sessionId}/messages: 400 quando não há corpo")
    void sendMessage_missingBody() throws Exception {
        mockMvc.perform(post("/chat/1/messages")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }
}