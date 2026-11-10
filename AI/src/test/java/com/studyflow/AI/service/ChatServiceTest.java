package com.studyflow.AI.service;

import com.studyflow.AI.chat.ChatMessage;
import com.studyflow.AI.entity.ChatSession;
import com.studyflow.AI.dto.chat.ChatMessageResponse;
import com.studyflow.AI.dto.chat.SendMessageRequest;
import com.studyflow.AI.entity.MaterialChunk;
import com.studyflow.AI.entity.Subject;
import com.studyflow.AI.ia.OllamaService;
import com.studyflow.AI.infra.exception.NotFoundException;
import com.studyflow.AI.repository.ChatMessageRepository;
import com.studyflow.AI.repository.ChatSessionRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {

    @Mock
    private ChatMessageRepository messageRepository;

    @Mock
    private ChatSessionRepository sessionRepository;

    @Mock
    private OllamaService ollamaService;

    @Mock
    private SemanticSearchService semanticSearchService;

    @InjectMocks
    private ChatService service;

    @Test
    @DisplayName("sendMessage: salva a mensagem do usuário, chama a IA e salva a resposta")
    void sendMessage_savesBothMessages() {
        ChatSession session = new ChatSession(1L, null, null);
        when(sessionRepository.findById(1L)).thenReturn(Optional.of(session));
        when(ollamaService.generate(anyString())).thenReturn("Olá, como posso ajudar?");
        when(messageRepository.save(any(ChatMessage.class))).thenAnswer(invocation -> {
            ChatMessage message = invocation.getArgument(0);
            if ("ASSISTANT".equals(message.getRole())) {
                message.setId(10L);
            }
            return message;
        });

        ChatMessageResponse response =
                service.sendMessage(
                        1L,
                        new SendMessageRequest("Oi")
                );

        ArgumentCaptor<ChatMessage> captor =
                ArgumentCaptor.forClass(
                        ChatMessage.class
                );

        verify(
                messageRepository,
                times(2)
        ).save(captor.capture());

        List<ChatMessage> saved =
                captor.getAllValues();

        assertThat(saved.get(0).getRole())
                .isEqualTo("USER");

        assertThat(saved.get(0).getContent())
                .isEqualTo("Oi");

        assertThat(saved.get(0).getSession())
                .isSameAs(session);

        assertThat(saved.get(1).getRole())
                .isEqualTo("ASSISTANT");

        assertThat(saved.get(1).getContent())
                .isEqualTo("Olá, como posso ajudar?");

        assertThat(saved.get(1).getSession())
                .isSameAs(session);

        assertThat(response.id())
                .isEqualTo(10L);

        assertThat(response.role())
                .isEqualTo("ASSISTANT");

        assertThat(response.content())
                .isEqualTo("Olá, como posso ajudar?");
    }

    @Test
    @DisplayName("sendMessage: a mensagem do usuário é salva antes de chamar a IA")
    void sendMessage_savesUserMessageBeforeCallingAi() {
        when(sessionRepository.findById(1L))
                .thenReturn(Optional.of(new ChatSession(1L, null, null)));
        when(ollamaService.generate(anyString())).thenReturn("Resposta");

        service.sendMessage(1L, new SendMessageRequest("Pergunta"));

        InOrder order = inOrder(messageRepository, ollamaService);
        order.verify(messageRepository).save(any(ChatMessage.class));
        order.verify(ollamaService).generate(anyString());
        order.verify(messageRepository).save(any(ChatMessage.class));
    }

    @Test
    @DisplayName("sendMessage: inclui a pergunta no prompt enviado à IA")
    void sendMessage_promptContainsQuestion() {
        when(sessionRepository.findById(1L))
                .thenReturn(Optional.of(new ChatSession(1L, null, null)));
        when(ollamaService.generate(anyString())).thenReturn("Resposta");

        service.sendMessage(1L, new SendMessageRequest("O que é recursão?"));

        ArgumentCaptor<String> prompt = ArgumentCaptor.forClass(String.class);
        verify(ollamaService).generate(prompt.capture());

        assertThat(prompt.getValue()).contains("O que é recursão?");
    }

    @Test
    @DisplayName("sendMessage: inclui o histórico anterior da sessão no prompt")
    void sendMessage_promptContainsHistory() {
        ChatSession session = new ChatSession(1L, null, null);
        when(sessionRepository.findById(1L)).thenReturn(Optional.of(session));

        ChatMessage previousUser = new ChatMessage(session, "USER", "Mensagem antiga");
        previousUser.setId(1L);
        ChatMessage previousAssistant = new ChatMessage(session, "ASSISTANT", "Resposta antiga");
        previousAssistant.setId(2L);
        when(messageRepository.findAllBySessionId(1L))
                .thenReturn(List.of(previousAssistant, previousUser)); // fora de ordem de propósito

        when(ollamaService.generate(anyString())).thenReturn("Resposta nova");

        service.sendMessage(1L, new SendMessageRequest("Nova pergunta"));

        ArgumentCaptor<String> prompt = ArgumentCaptor.forClass(String.class);
        verify(ollamaService).generate(prompt.capture());

        assertThat(prompt.getValue())
                .contains("USER: Mensagem antiga")
                .contains("ASSISTANT: Resposta antiga");
        assertThat(prompt.getValue().indexOf("Mensagem antiga"))
                .isLessThan(prompt.getValue().indexOf("Resposta antiga"));
    }

    @Test
    @DisplayName("sendMessage: usa o conteúdo dos materiais da disciplina como contexto")
    void sendMessage_promptContainsSubjectContext() {
        Subject subject = new Subject();
        subject.setId(7L);
        ChatSession session = new ChatSession(1L, subject, null);
        when(sessionRepository.findById(1L)).thenReturn(Optional.of(session));

        MaterialChunk chunk = new MaterialChunk();
        chunk.setContent("Trecho relevante do PDF");
        when(semanticSearchService.searchBySubject(eq(7L), eq("Pergunta")))
                .thenReturn(List.of(chunk));

        when(ollamaService.generate(anyString())).thenReturn("Resposta");

        service.sendMessage(1L, new SendMessageRequest("Pergunta"));

        ArgumentCaptor<String> prompt = ArgumentCaptor.forClass(String.class);
        verify(ollamaService).generate(prompt.capture());

        assertThat(prompt.getValue()).contains("Trecho relevante do PDF");
    }

    @Test
    @DisplayName("sendMessage: não faz busca semântica quando a sessão não tem disciplina")
    void sendMessage_noSubject_skipsSemanticSearch() {
        when(sessionRepository.findById(1L))
                .thenReturn(Optional.of(new ChatSession(1L, null, null)));
        when(ollamaService.generate(anyString())).thenReturn("Resposta");

        service.sendMessage(1L, new SendMessageRequest("Oi"));

        verifyNoInteractions(semanticSearchService);
    }

    @Test
    @DisplayName("sendMessage: rejeita mensagem vazia sem salvar nem chamar a IA")
    void sendMessage_blankMessage() {
        when(sessionRepository.findById(1L))
                .thenReturn(Optional.of(new ChatSession(1L, null, null)));

        assertThatThrownBy(() -> service.sendMessage(1L, new SendMessageRequest("   ")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Message cannot be empty");

        verifyNoInteractions(messageRepository, ollamaService);
    }

    @Test
    @DisplayName("sendMessage: lança NotFoundException quando a sessão não existe")
    void sendMessage_sessionNotFound() {
        when(sessionRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.sendMessage(99L, new SendMessageRequest("Oi")))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Session not found");

        verifyNoInteractions(messageRepository, ollamaService);
    }

    @Test
    @DisplayName("sendMessage: propaga o erro da IA e não salva a resposta do assistente")
    void sendMessage_ollamaFails() {
        when(sessionRepository.findById(1L))
                .thenReturn(Optional.of(new ChatSession(1L, null, null)));
        when(ollamaService.generate(anyString()))
                .thenThrow(new RuntimeException("Ollama indisponível"));

        assertThatThrownBy(() -> service.sendMessage(1L, new SendMessageRequest("Oi")))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Ollama indisponível");

        ArgumentCaptor<ChatMessage> captor = ArgumentCaptor.forClass(ChatMessage.class);
        verify(messageRepository, times(1)).save(captor.capture());
        assertThat(captor.getValue().getRole()).isEqualTo("USER");
        verify(messageRepository, never()).save(argThat(m -> "ASSISTANT".equals(m.getRole())));
    }
}