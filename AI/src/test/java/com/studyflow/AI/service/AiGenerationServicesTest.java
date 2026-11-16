package com.studyflow.AI.service;

import com.studyflow.AI.dto.flashcard.GenerateFlashcardsRequest;
import com.studyflow.AI.dto.quiz.FollowUpQuestionResponse;
import com.studyflow.AI.dto.quiz.GenerateAdaptiveQuizRequest;
import com.studyflow.AI.dto.quiz.QuizQuestionResponse;
import com.studyflow.AI.entity.Flashcard;
import com.studyflow.AI.entity.QuizQuestion;
import com.studyflow.AI.entity.QuizSession;
import com.studyflow.AI.entity.Subject;
import com.studyflow.AI.infra.exception.AiResponseException;
import com.studyflow.AI.infra.exception.NotFoundException;
import com.studyflow.AI.repository.FlashcardRepository;
import com.studyflow.AI.repository.QuizQuestionRepository;
import com.studyflow.AI.repository.QuizSessionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AiGenerationServicesTest {

    @Mock
    private FlashcardRepository flashcardRepository;

    @Mock
    private GenerationContextService contextService;

    @Mock
    private OllamaService ollamaService;

    @Mock
    private SubjectOwnershipService ownershipService;

    @Mock
    private StudyAnalyticsService analyticsService;

    @Mock
    private QuizSessionRepository quizSessionRepository;

    @Mock
    private QuizQuestionRepository quizQuestionRepository;

    @Mock
    private TransactionTemplate transactionTemplate;

    private FlashcardService flashcardService;

    private AdaptiveQuizService adaptiveQuizService;

    private FollowUpQuestionService followUpQuestionService;

    @BeforeEach
    void initializeServices() {
        flashcardService = new FlashcardService(
                flashcardRepository,
                contextService,
                ollamaService,
                ownershipService
        );

        adaptiveQuizService = new AdaptiveQuizService(
                analyticsService,
                contextService,
                quizSessionRepository,
                quizQuestionRepository,
                ollamaService,
                ownershipService,
                transactionTemplate
        );

        followUpQuestionService = new FollowUpQuestionService(
                quizQuestionRepository,
                ollamaService,
                ownershipService
        );

        lenient().when(ownershipService.validateOwner(8L)).thenReturn(subject());

        // Executa o callback da transação diretamente.
        lenient().when(transactionTemplate.execute(any()))
                .thenAnswer(invocation -> {
                    TransactionCallback<?> callback = invocation.getArgument(0);
                    return callback.doInTransaction(null);
                });
    }

    // ---------------------------------------------------------------- flashcards

    @Test
    @DisplayName("FlashcardService: filtra itens inválidos e aceita resposta com texto extra")
    void flashcardsAcceptDirtyResponseAndFilterInvalidItems() {
        when(contextService.resolve(eq(8L), isNull(), any(Integer.class)))
                .thenReturn(Optional.of("Conteúdo de teste"));

        when(ollamaService.generate(any()))
                .thenReturn("Aqui está o resultado:\n```json\n"
                        + "[{\"question\":\"  O que é Java?  \",\"answer\":\"  Uma linguagem.  \"},"
                        + "{\"question\":\"   \",\"answer\":\"Inválido\"},"
                        + "{\"question\":\"O que é JVM?\",\"answer\":\"Máquina virtual\"}]"
                        + "\n``` Fim.");

        when(flashcardRepository.saveAll(any()))
                .thenAnswer(invocation -> {
                    List<Flashcard> cards = invocation.getArgument(0);

                    for (int i = 0; i < cards.size(); i++) {
                        cards.get(i).setId((long) i + 1);
                    }

                    return cards;
                });

        var result = flashcardService.generate(
                8L,
                new GenerateFlashcardsRequest(10, null)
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
        when(contextService.resolve(eq(8L), isNull(), any(Integer.class)))
                .thenReturn(Optional.of("Conteúdo"));

        when(ollamaService.generate(any()))
                .thenReturn("[{\"question\":\"\",\"answer\":\"resposta\"}]");

        assertThatThrownBy(() ->
                flashcardService.generate(8L, new GenerateFlashcardsRequest(4, null))
        )
                .isInstanceOf(AiResponseException.class)
                .hasMessage("A IA não retornou flashcards válidos");

        verify(flashcardRepository, never()).saveAll(any());
    }

    @Test
    @DisplayName("FlashcardService: sem material e sem tema lança IllegalArgumentException")
    void flashcardsRequireMaterialOrTopic() {
        when(contextService.resolve(eq(8L), isNull(), any(Integer.class)))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                flashcardService.generate(8L, new GenerateFlashcardsRequest(4, "  "))
        ).isInstanceOf(IllegalArgumentException.class);

        verify(ollamaService, never()).generate(any());
    }

    @Test
    @DisplayName("FlashcardService: com tema e sem material usa o conhecimento do modelo")
    void flashcardsByTopicWithoutMaterial() {
        when(contextService.resolve(eq(8L), eq("Cinemática"), any(Integer.class)))
                .thenReturn(Optional.empty());

        when(ollamaService.generate(any()))
                .thenReturn("[{\"question\":\"O que é MRU?\",\"answer\":\"Velocidade constante.\"}]");

        when(flashcardRepository.saveAll(any()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var result = flashcardService.generate(
                8L,
                new GenerateFlashcardsRequest(1, "  Cinemática ")
        );

        assertThat(result).hasSize(1);

        ArgumentCaptor<String> prompt = ArgumentCaptor.forClass(String.class);
        verify(ollamaService).generate(prompt.capture());

        assertThat(prompt.getValue())
                .contains("Cinemática")
                .contains("conhecimento")
                .doesNotContain("CONTEÚDO:");
    }

    // ------------------------------------------------------------------- quiz

    @Test
    @DisplayName("AdaptiveQuizService: aceita JSON com texto extra e descarta questões inválidas")
    void adaptiveQuizAcceptsDirtyResponseAndFiltersInvalidQuestions() {
        stubQuizPersistence();

        when(contextService.resolve(eq(8L), isNull(), any(Integer.class)))
                .thenReturn(Optional.of("Conteúdo de teste"));

        when(ollamaService.generate(any()))
                .thenReturn("Questões geradas:\n```json\n["
                        + questionJson("Questão válida", "E") + ","
                        + questionJson("Questão com alternativa inválida", "AX") + ","
                        + questionJson("Questão com alternativa F", "F") + ","
                        + "{\"question\":\"incompleta\",\"correctAnswer\":\"A\"}]"
                        + "\n```\nFim.");

        var response = adaptiveQuizService.generateAdaptiveQuiz(
                8L,
                new GenerateAdaptiveQuizRequest(5, "medium", null)
        );

        assertThat(response.sessionId()).isEqualTo(44L);
        assertThat(response.totalQuestions()).isEqualTo(1);
        assertThat(response.difficulty()).isEqualTo("MEDIUM");
        assertThat(response.questions()).hasSize(1);
        assertThat(response.questions().getFirst().id()).isEqualTo(100L);
        assertThat(response.questions().getFirst().question()).isEqualTo("Questão válida");
        assertThat(response.questions().getFirst().optionE()).isEqualTo("E1");

        ArgumentCaptor<String> prompt = ArgumentCaptor.forClass(String.class);
        verify(ollamaService).generate(prompt.capture());

        assertThat(prompt.getValue())
                .contains("nível MEDIUM")
                .contains("ENEM")
                .contains("optionE")
                .contains("CONTEXTO:");
    }

    @Test
    @DisplayName("AdaptiveQuizService: descarta questão com alternativas repetidas ou sem a E")
    void adaptiveQuizRejectsDuplicateOrMissingOptions() {
        when(contextService.resolve(eq(8L), isNull(), any(Integer.class)))
                .thenReturn(Optional.of("Conteúdo"));

        String duplicated = "{\"topic\":\"Java\",\"question\":\"Q\","
                + "\"optionA\":\"Mesma\",\"optionB\":\" mesma \","
                + "\"optionC\":\"C1\",\"optionD\":\"D1\",\"optionE\":\"E1\","
                + "\"correctAnswer\":\"A\"}";

        String withoutE = "{\"topic\":\"Java\",\"question\":\"Q\","
                + "\"optionA\":\"A1\",\"optionB\":\"B1\","
                + "\"optionC\":\"C1\",\"optionD\":\"D1\","
                + "\"correctAnswer\":\"A\"}";

        when(ollamaService.generate(any()))
                .thenReturn("[" + duplicated + "," + withoutE + "]");

        assertThatThrownBy(() ->
                adaptiveQuizService.generateAdaptiveQuiz(
                        8L,
                        new GenerateAdaptiveQuizRequest(3, null, null)
                )
        )
                .isInstanceOf(AiResponseException.class)
                .hasMessage("A IA não retornou questões válidas");

        verify(quizSessionRepository, never()).save(any());
    }

    @Test
    @DisplayName("AdaptiveQuizService: gera por tema sem material usando o conhecimento do modelo")
    void adaptiveQuizByTopicWithoutMaterial() {
        stubQuizPersistence();

        when(contextService.resolve(eq(8L), eq("Funções do 1º grau"), any(Integer.class)))
                .thenReturn(Optional.empty());

        when(ollamaService.generate(any()))
                .thenReturn("[" + questionJsonWithoutTopic("Q1", "C") + "]");

        var response = adaptiveQuizService.generateAdaptiveQuiz(
                8L,
                new GenerateAdaptiveQuizRequest(1, "EASY", "  Funções do 1º grau ")
        );

        assertThat(response.totalQuestions()).isEqualTo(1);

        ArgumentCaptor<String> prompt = ArgumentCaptor.forClass(String.class);
        verify(ollamaService).generate(prompt.capture());

        assertThat(prompt.getValue())
                .contains("Funções do 1º grau")
                .contains("conhecimento")
                .doesNotContain("CONTEXTO:");

        // Com tema explícito, os pontos fracos não são consultados.
        verify(analyticsService, never()).getWeaknesses(any());

        // Sem "topic" no JSON da IA, usa o tema pedido (e não "Geral").
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<QuizQuestion>> saved =
                (ArgumentCaptor<List<QuizQuestion>>) (ArgumentCaptor<?>) ArgumentCaptor.forClass(List.class);
        verify(quizQuestionRepository).saveAll(saved.capture());
        assertThat(saved.getValue().getFirst().getTopic()).isEqualTo("Funções do 1º grau");
    }

    @Test
    @DisplayName("AdaptiveQuizService: sem material e sem tema lança IllegalArgumentException")
    void adaptiveQuizRequiresMaterialOrTopic() {
        when(contextService.resolve(eq(8L), isNull(), any(Integer.class)))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                adaptiveQuizService.generateAdaptiveQuiz(
                        8L,
                        new GenerateAdaptiveQuizRequest(3, null, "")
                )
        ).isInstanceOf(IllegalArgumentException.class);

        verify(ollamaService, never()).generate(any());


    }

    @Test
    @DisplayName("AdaptiveQuizService: recupera sessão com questões ordenadas por id")
    void retrievesQuizSession() {
        QuizSession session = new QuizSession();
        session.setId(44L);
        session.setSubject(subject());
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

        // Questões antigas (4 alternativas) continuam válidas, com optionE nula.
        assertThat(response.questions())
                .extracting(QuizQuestionResponse::optionE)
                .containsOnlyNulls();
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

    // --------------------------------------------------------------- follow-up

    @Test
    @DisplayName("FollowUpQuestionService: interpreta resposta com texto extra e 5 alternativas")
    void followUpAcceptsDirtyResponse() {
        when(quizQuestionRepository.findById(21L))
                .thenReturn(Optional.of(originalQuestion()));

        when(ollamaService.generate(any()))
                .thenReturn("Segue a questão:\n{"
                        + "\"topic\":\" Redes \",\"question\":\" Nova questão? \","
                        + "\"optionA\":\" A1 \",\"optionB\":\" B1 \","
                        + "\"optionC\":\" C1 \",\"optionD\":\" D1 \",\"optionE\":\" E1 \","
                        + "\"correctAnswer\":\" e \"} fim");

        FollowUpQuestionResponse response =
                followUpQuestionService.generate(21L);

        assertThat(response.topic()).isEqualTo("Redes");
        assertThat(response.question()).isEqualTo("Nova questão?");
        assertThat(response.optionA()).isEqualTo("A1");
        assertThat(response.optionE()).isEqualTo("E1");
        assertThat(response.correctAnswer()).isEqualTo("E");
    }

    @Test
    @DisplayName("FollowUpQuestionService: rejeita alternativa correta fora de A a E")
    void followUpRejectsInvalidCorrectAnswer() {
        when(quizQuestionRepository.findById(21L))
                .thenReturn(Optional.of(originalQuestion()));

        when(ollamaService.generate(any()))
                .thenReturn(fullFollowUp("F"));

        assertThatThrownBy(() ->
                followUpQuestionService.generate(21L)
        )
                .isInstanceOf(AiResponseException.class)
                .hasMessage("A IA retornou uma alternativa correta inválida");
    }

    @Test
    @DisplayName("FollowUpQuestionService: rejeita alternativas repetidas")
    void followUpRejectsDuplicateOptions() {
        when(quizQuestionRepository.findById(21L))
                .thenReturn(Optional.of(originalQuestion()));

        when(ollamaService.generate(any()))
                .thenReturn("{\"topic\":\"Redes\",\"question\":\"Q?\","
                        + "\"optionA\":\"X\",\"optionB\":\"x\",\"optionC\":\"C\","
                        + "\"optionD\":\"D\",\"optionE\":\"E\",\"correctAnswer\":\"A\"}");

        assertThatThrownBy(() ->
                followUpQuestionService.generate(21L)
        )
                .isInstanceOf(AiResponseException.class)
                .hasMessage("A IA retornou alternativas repetidas");
    }

    @Test
    @DisplayName("FollowUpQuestionService: rejeita questão incompleta (sem a alternativa E)")
    void followUpRejectsIncompleteQuestion() {
        when(quizQuestionRepository.findById(21L))
                .thenReturn(Optional.of(originalQuestion()));

        when(ollamaService.generate(any()))
                .thenReturn("{\"question\":\"Q?\",\"correctAnswer\":\"A\","
                        + "\"optionA\":\"A\",\"optionB\":\"B\",\"optionC\":\"C\",\"optionD\":\"D\"}");

        assertThatThrownBy(() ->
                followUpQuestionService.generate(21L)
        )
                .isInstanceOf(AiResponseException.class)
                .hasMessageContaining("A IA retornou uma questão incompleta")
                .hasMessageContaining("optionE");
    }

    // ----------------------------------------------------------------- helpers

    private void stubQuizPersistence() {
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
    }

    private Subject subject() {
        Subject subject = new Subject();
        subject.setId(8L);
        return subject;
    }

    private String questionJson(String text, String correct) {
        return "{\"topic\":\"Java\",\"question\":\"" + text + "\","
                + "\"optionA\":\"A1\",\"optionB\":\"B1\","
                + "\"optionC\":\"C1\",\"optionD\":\"D1\",\"optionE\":\"E1\","
                + "\"correctAnswer\":\"" + correct + "\"}";
    }

    private String questionJsonWithoutTopic(String text, String correct) {
        return "{\"question\":\"" + text + "\","
                + "\"optionA\":\"A1\",\"optionB\":\"B1\","
                + "\"optionC\":\"C1\",\"optionD\":\"D1\",\"optionE\":\"E1\","
                + "\"correctAnswer\":\"" + correct + "\"}";
    }

    private String fullFollowUp(String correct) {
        return "{\"topic\":\"Redes\",\"question\":\"Q?\","
                + "\"optionA\":\"A\",\"optionB\":\"B\",\"optionC\":\"C\","
                + "\"optionD\":\"D\",\"optionE\":\"E\","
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
        QuizSession session = new QuizSession();
        session.setSubject(subject());

        QuizQuestion question = new QuizQuestion();
        question.setId(21L);
        question.setSession(session);
        question.setTopic("Redes");
        question.setQuestion("O que é TCP?");
        return question;
    }
}