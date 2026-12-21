
package com.studyflow.AI.service;

import com.studyflow.AI.entity.Subject;

import com.studyflow.AI.dto.quiz.SubmitAnswerRequest;
import com.studyflow.AI.entity.QuizAttempt;
import com.studyflow.AI.entity.QuizQuestion;
import com.studyflow.AI.entity.QuizSession;
import com.studyflow.AI.infra.exception.ConflictException;
import com.studyflow.AI.infra.exception.NotFoundException;
import com.studyflow.AI.repository.QuizAttemptRepository;
import com.studyflow.AI.repository.QuizQuestionRepository;
import com.studyflow.AI.repository.QuizSessionRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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
class QuizServiceTest {

    @Mock
    private QuizExplanationService explanationService;

    @Mock
    private QuizQuestionRepository questionRepository;

    @Mock
    private QuizAttemptRepository attemptRepository;

    @Mock
    private QuizSessionRepository sessionRepository;

    @Mock
    private SubjectOwnershipService ownershipService;

    @InjectMocks
    private QuizService service;

    @Test
    @DisplayName("QuizService: registra resposta correta após normalizar espaços e caixa")
    void submitCorrectAnswer() {
        QuizQuestion question = question();

        when(questionRepository.findById(10L))
                .thenReturn(Optional.of(question));
        when(attemptRepository.existsByQuestionId(10L))
                .thenReturn(false);

        var response = service.submitAnswer(
                10L,
                new SubmitAnswerRequest(" a ")
        );

        assertThat(response.correct()).isTrue();
        assertThat(response.correctAnswer()).isEqualTo("A");
        assertThat(response.explanation()).isNull();

        ArgumentCaptor<QuizAttempt> captor =
                ArgumentCaptor.forClass(QuizAttempt.class);

        verify(attemptRepository).save(captor.capture());

        assertThat(captor.getValue().getUserAnswer()).isEqualTo("A");
        assertThat(captor.getValue().getCorrect()).isTrue();

        verifyNoInteractions(explanationService);
    }

    @Test
    @DisplayName("QuizService: registra resposta errada e solicita explicação")
    void submitWrongAnswer() {
        QuizQuestion question = question();

        when(questionRepository.findById(10L))
                .thenReturn(Optional.of(question));
        when(attemptRepository.existsByQuestionId(10L))
                .thenReturn(false);
        when(explanationService.explain(question))
                .thenReturn("A alternativa correta é A.");

        var response = service.submitAnswer(
                10L,
                new SubmitAnswerRequest("B")
        );

        assertThat(response.correct()).isFalse();
        assertThat(response.explanation())
                .isEqualTo("A alternativa correta é A.");

        verify(explanationService).explain(question);
    }

    @Test
    @DisplayName("QuizService: impede responder duas vezes à mesma questão")
    void rejectsDuplicateAttempt() {
        when(questionRepository.findById(10L))
                .thenReturn(Optional.of(question()));
        when(attemptRepository.existsByQuestionId(10L))
                .thenReturn(true);

        assertThatThrownBy(() ->
                service.submitAnswer(10L, new SubmitAnswerRequest("A"))
        )
                .isInstanceOf(ConflictException.class)
                .hasMessage("This question has already been answered");

        verify(attemptRepository, never()).save(any());
        verifyNoInteractions(explanationService);
    }

    @Test
    @DisplayName("QuizService: retorna NotFound quando a questão não existe")
    void questionNotFound() {
        when(questionRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                service.submitAnswer(99L, new SubmitAnswerRequest("A"))
        )
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Question not found");

        verifyNoInteractions(attemptRepository, explanationService);
    }

    @Test
    @DisplayName("QuizService: calcula resultado usando total da sessão e atualiza score")
    void calculatesResultAndUpdatesScore() {
        QuizSession session = new QuizSession();
        session.setId(3L);
        session.setSubject(new Subject());
        session.setTotalQuestions(5);

        when(sessionRepository.findById(3L))
                .thenReturn(Optional.of(session));

        when(attemptRepository.findAllByQuestionSessionId(3L))
                .thenReturn(List.of(
                        attempt(true),
                        attempt(true),
                        attempt(false)
                ));

        var result = service.getResult(3L);

        assertThat(result.total()).isEqualTo(5);
        assertThat(result.correct()).isEqualTo(2);
        assertThat(result.percentage()).isEqualTo(40.0);
        assertThat(session.getScore()).isEqualTo(40);

        verify(sessionRepository).save(session);
        verify(questionRepository, never()).findAllBySessionId(3L);
    }

    @Test
    @DisplayName("QuizService: usa contagem de questões quando total da sessão é nulo")
    void fallsBackToQuestionCount() {
        QuizSession session = new QuizSession();
        session.setId(4L);
        session.setSubject(new Subject());
        session.setTotalQuestions(null);

        when(sessionRepository.findById(4L))
                .thenReturn(Optional.of(session));

        when(attemptRepository.findAllByQuestionSessionId(4L))
                .thenReturn(List.of(attempt(true)));

        when(questionRepository.findAllBySessionId(4L))
                .thenReturn(List.of(
                        question(),
                        question(),
                        question(),
                        question()
                ));

        var result = service.getResult(4L);

        assertThat(result.total()).isEqualTo(4);
        assertThat(result.correct()).isEqualTo(1);
        assertThat(result.percentage()).isEqualTo(25.0);
        assertThat(session.getScore()).isEqualTo(25);
    }

    @Test
    @DisplayName("QuizService: rejeita resultado de sessão inexistente")
    void sessionNotFound() {
        when(sessionRepository.findById(404L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getResult(404L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Quiz session not found");

        verifyNoInteractions(attemptRepository, questionRepository);
    }

    @Test
    @DisplayName("QuizService: calcula zero por cento para sessão sem questões")
    void zeroQuestions() {
        QuizSession session = new QuizSession();
        session.setId(5L);
        session.setSubject(new Subject());
        session.setTotalQuestions(0);

        when(sessionRepository.findById(5L))
                .thenReturn(Optional.of(session));

        when(attemptRepository.findAllByQuestionSessionId(5L))
                .thenReturn(List.of());

        var result = service.getResult(5L);

        assertThat(result.total()).isZero();
        assertThat(result.correct()).isZero();
        assertThat(result.percentage()).isEqualTo(0.0);
        assertThat(session.getScore()).isZero();
    }

    private QuizQuestion question() {
        QuizQuestion question = new QuizQuestion();
        question.setId(10L);
        question.setCorrectAnswer("A");
        QuizSession session = new QuizSession();
        session.setSubject(new Subject());
        question.setSession(session);
        return question;
    }

    private QuizAttempt attempt(boolean correct) {
        QuizAttempt attempt = new QuizAttempt();
        attempt.setCorrect(correct);
        return attempt;
    }
}
