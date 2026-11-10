
package com.studyflow.AI.service;

import com.studyflow.AI.dto.flashcard.GenerateFlashcardsRequest;
import com.studyflow.AI.dto.quiz.FollowUpQuestionResponse;
import com.studyflow.AI.dto.quiz.GenerateAdaptiveQuizRequest;
import com.studyflow.AI.dto.quiz.QuizQuestionResponse;
import com.studyflow.AI.entity.MaterialChunk;
import com.studyflow.AI.entity.QuizQuestion;
import com.studyflow.AI.entity.QuizSession;
import com.studyflow.AI.entity.Subject;
import com.studyflow.AI.ia.OllamaService;
import com.studyflow.AI.infra.exception.AiResponseException;
import com.studyflow.AI.infra.exception.NotFoundException;
import com.studyflow.AI.repository.FlashcardRepository;
import com.studyflow.AI.repository.MaterialChunkRepository;
import com.studyflow.AI.repository.QuizQuestionRepository;
import com.studyflow.AI.repository.QuizSessionRepository;
import com.studyflow.AI.repository.SubjectRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AiGenerationServicesTest {

    @Mock
    private FlashcardRepository flashcardRepository;

    @Mock
    private SubjectRepository subjectRepository;

    @Mock
    private MaterialChunkRepository materialChunkRepository;

    @Mock
    private OllamaService ollamaService;

    private FlashcardService flashcardService;

    @Mock
    private StudyAnalyticsService analyticsService;

    @Mock
    private QuizSessionRepository quizSessionRepository;

    @Mock
    private QuizQuestionRepository quizQuestionRepository;

    private AdaptiveQuizService adaptiveQuizService;

    @Mock
    private QuizQuestionRepository followUpRepository;

    @Mock
    private OllamaService followUpOllamaService;

    private FollowUpQuestionService followUpQuestionService;

    @BeforeEach
    void initializeServices() {
        flashcardService = new FlashcardService(
                flashcardRepository,
                subjectRepository,
                materialChunkRepository,
                ollamaService
        );

        adaptiveQuizService = new AdaptiveQuizService(
                analyticsService,
                subjectRepository,
                materialChunkRepository,
                quizSessionRepository,
                quizQuestionRepository,
                ollamaService
        );

        followUpQuestionService = new FollowUpQuestionService(
                followUpRepository,
                followUpOllamaService
        );
    }

    @Test
    @DisplayName("FlashcardService: filtra itens inválidos e aceita resposta com texto extra")
    void flashcardsAcceptDirtyResponseAndFilterInvalidItems() {
        Subject subject = subject();

        when(subjectRepository.findById(8L))
                .thenReturn(Optional.of(subject));

        when(materialChunkRepository.findAllBySubjectId(8L))
                .thenReturn(List.of(chunk("Conteúdo de teste")));

        when(ollamaService.generate(any()))
                .thenReturn("Aqui está o resultado:\n```json\n"
                        + "[{\"question\":\"  O que é Java?  \",\"answer\":\"  Uma linguagem.  \"},"
                        + "{\"question\":\"   \",\"answer\":\"Inválido\"},"
                        + "{\"question\":\"O que é JVM?\",\"answer\":\"Máquina virtual\"}]"
                        + "\n``` Fim.");

        when(flashcardRepository.saveAll(any()))
                .thenAnswer(invocation -> {
                    List<com.studyflow.AI.entity.Flashcard> cards =
                            invocation.getArgument(0);

                    for (int i = 0; i < cards.size(); i++) {
                        cards.get(i).setId((long) i + 1);
                    }

                    return cards;
                });

        var result = flashcardService.generate(
                8L,
                new GenerateFlashcardsRequest(10)
        );

        assertThat(result).hasSize(2);
        assertThat(result.get(0).id()).isEqualTo(1L);
        assertThat(result.get(0).question()).isEqualTo("O que é Java?");
        assertThat(result.get(0).answer()).isEqualTo("Uma linguagem.");
        assertThat(result.get(1).question()).isEqualTo("O que é JVM?");
    }

    @Test
    @DisplayName("FlashcardService: lança AiResponseException quando nenhum flashcard é válido")
    void flashcardsRejectWhenNoValidItems() {
        when(subjectRepository.findById(8L))
                .thenReturn(Optional.of(subject()));

        when(materialChunkRepository.findAllBySubjectId(8L))
                .thenReturn(List.of(chunk("Conteúdo")));

        when(ollamaService.generate(any()))
                .thenReturn("[{\"question\":\"\",\"answer\":\"resposta\"}]");

        assertThatThrownBy(() ->
                flashcardService.generate(
                        8L,
                        new GenerateFlashcardsRequest(4)
                )
        )
                .isInstanceOf(AiResponseException.class)
                .hasMessage("A IA não retornou flashcards válidos");

        verify(flashcardRepository, never()).saveAll(any());
    }

    @Test
    @DisplayName("AdaptiveQuizService: aceita JSON com texto extra e descarta questões inválidas")
    void adaptiveQuizAcceptsDirtyResponseAndFiltersInvalidQuestions() {
        Subject subject = subject();

        when(subjectRepository.findById(8L))
                .thenReturn(Optional.of(subject));

        when(analyticsService.analyze(8L))
                .thenReturn(List.of());

        when(materialChunkRepository.findAllBySubjectId(8L))
                .thenReturn(List.of(chunk("Conteúdo de teste")));

        when(ollamaService.generate(any()))
                .thenReturn("Questões geradas:\n```json\n["
                        + questionJson("Questão válida", "B") + ","
                        + questionJson("Questão com alternativa inválida", "AX") + ","
                        + "{\"question\":\"incompleta\",\"correctAnswer\":\"A\"}]"
                        + "\n```\nFim.");

        when(quizSessionRepository.save(any(QuizSession.class)))
                .thenAnswer(invocation -> {
                    QuizSession session = invocation.getArgument(0);
                    session.setId(44L);
                    return session;
                });

        when(quizQuestionRepository.saveAll(any()))
                .thenAnswer(invocation -> {
                    List<QuizQuestion> questions = invocation.getArgument(0);

                    for (int i = 0; i < questions.size(); i++) {
                        questions.get(i).setId((long) i + 100);
                    }

                    return questions;
                });

        var response = adaptiveQuizService.generateAdaptiveQuiz(
                8L,
                new GenerateAdaptiveQuizRequest(5, "medium")
        );

        assertThat(response.sessionId()).isEqualTo(44L);
        assertThat(response.totalQuestions()).isEqualTo(1);
        assertThat(response.difficulty()).isEqualTo("MEDIUM");
        assertThat(response.questions()).hasSize(1);
        assertThat(response.questions().getFirst().id()).isEqualTo(100L);
        assertThat(response.questions().getFirst().question())
                .isEqualTo("Questão válida");

        ArgumentCaptor<String> prompt =
                ArgumentCaptor.forClass(String.class);

        verify(ollamaService).generate(prompt.capture());

        assertThat(prompt.getValue()).contains("nível MEDIUM");
    }

    @Test
    @DisplayName("AdaptiveQuizService: recupera sessão com questões ordenadas por id")
    void retrievesQuizSession() {
        QuizSession session = new QuizSession();
        session.setId(44L);
        session.setTotalQuestions(2);
        session.setDifficulty("MEDIUM");

        QuizQuestion later = questionForSession(102L, "Questão 2");
        QuizQuestion earlier = questionForSession(101L, "Questão 1");

        when(quizSessionRepository.findById(44L))
                .thenReturn(Optional.of(session));

        when(quizQuestionRepository.findAllBySessionId(44L))
                .thenReturn(List.of(later, earlier));

        var response = adaptiveQuizService.getSession(44L);

        assertThat(response.sessionId()).isEqualTo(44L);
        assertThat(response.totalQuestions()).isEqualTo(2);
        assertThat(response.difficulty()).isEqualTo("MEDIUM");

        assertThat(response.questions())
                .extracting(QuizQuestionResponse::id)
                .containsExactly(101L, 102L);

        assertThat(response.questions())
                .extracting(QuizQuestionResponse::question)
                .containsExactly("Questão 1", "Questão 2");
    }

    @Test
    @DisplayName("AdaptiveQuizService: lança NotFound quando sessão solicitada não existe")
    void getSessionNotFound() {
        when(quizSessionRepository.findById(404L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                adaptiveQuizService.getSession(404L)
        )
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Quiz session not found");
    }

    @Test
    @DisplayName("AdaptiveQuizService: lança AiResponseException quando nenhuma questão é válida")
    void adaptiveQuizRejectsWhenNoValidQuestions() {
        when(subjectRepository.findById(8L))
                .thenReturn(Optional.of(subject()));

        when(analyticsService.analyze(8L))
                .thenReturn(List.of());

        when(materialChunkRepository.findAllBySubjectId(8L))
                .thenReturn(List.of(chunk("Conteúdo")));

        when(ollamaService.generate(any()))
                .thenReturn("[{\"question\":\"sem alternativas\",\"correctAnswer\":\"Z\"}]");

        assertThatThrownBy(() ->
                adaptiveQuizService.generateAdaptiveQuiz(
                        8L,
                        new GenerateAdaptiveQuizRequest(3, null)
                )
        )
                .isInstanceOf(AiResponseException.class)
                .hasMessage("A IA não retornou questões válidas");

        verify(quizSessionRepository, never()).save(any());
    }

    @Test
    @DisplayName("FollowUpQuestionService: interpreta resposta com texto extra")
    void followUpAcceptsDirtyResponse() {
        when(followUpRepository.findById(21L))
                .thenReturn(Optional.of(originalQuestion()));

        when(followUpOllamaService.generate(any()))
                .thenReturn("Segue a questão:\n{"
                        + "\"topic\":\" Redes \",\"question\":\" Nova questão? \","
                        + "\"optionA\":\" A1 \",\"optionB\":\" B1 \","
                        + "\"optionC\":\" C1 \",\"optionD\":\" D1 \","
                        + "\"correctAnswer\":\" c \"} fim");

        FollowUpQuestionResponse response =
                followUpQuestionService.generate(21L);

        assertThat(response.topic()).isEqualTo("Redes");
        assertThat(response.question()).isEqualTo("Nova questão?");
        assertThat(response.optionA()).isEqualTo("A1");
        assertThat(response.correctAnswer()).isEqualTo("C");
    }

    @Test
    @DisplayName("FollowUpQuestionService: rejeita alternativa correta fora de A a D")
    void followUpRejectsInvalidCorrectAnswer() {
        when(followUpRepository.findById(21L))
                .thenReturn(Optional.of(originalQuestion()));

        when(followUpOllamaService.generate(any()))
                .thenReturn("{"
                        + "\"topic\":\"Redes\",\"question\":\"Q?\","
                        + "\"optionA\":\"A\",\"optionB\":\"B\","
                        + "\"optionC\":\"C\",\"optionD\":\"D\","
                        + "\"correctAnswer\":\"AX\"}");

        assertThatThrownBy(() ->
                followUpQuestionService.generate(21L)
        )
                .isInstanceOf(AiResponseException.class)
                .hasMessage("A IA retornou uma alternativa correta inválida");
    }

    @Test
    @DisplayName("FollowUpQuestionService: rejeita questão incompleta")
    void followUpRejectsIncompleteQuestion() {
        when(followUpRepository.findById(21L))
                .thenReturn(Optional.of(originalQuestion()));

        when(followUpOllamaService.generate(any()))
                .thenReturn("{\"question\":\"Q?\"}");

        assertThatThrownBy(() ->
                followUpQuestionService.generate(21L)
        )
                .isInstanceOf(AiResponseException.class)
                .hasMessageContaining("A IA retornou uma questão incompleta");
    }

    private Subject subject() {
        Subject subject = new Subject();
        subject.setId(8L);
        return subject;
    }

    private MaterialChunk chunk(String content) {
        MaterialChunk chunk = new MaterialChunk();
        chunk.setContent(content);
        return chunk;
    }

    private String questionJson(String text, String correct) {
        return "{\"topic\":\"Java\",\"question\":\"" + text + "\","
                + "\"optionA\":\"A1\",\"optionB\":\"B1\","
                + "\"optionC\":\"C1\",\"optionD\":\"D1\","
                + "\"correctAnswer\":\"" + correct + "\"}";
    }

    private QuizQuestion questionForSession(Long id, String text) {
        QuizQuestion question = new QuizQuestion();
        question.setId(id);
        question.setQuestion(text);
        question.setOptionA("A");
        question.setOptionB("B");
        question.setOptionC("C");
        question.setOptionD("D");
        question.setCorrectAnswer("A");
        return question;
    }

    private QuizQuestion originalQuestion() {
        QuizQuestion question = new QuizQuestion();
        question.setId(21L);
        question.setTopic("Redes");
        question.setQuestion("O que é TCP?");
        return question;
    }
}
