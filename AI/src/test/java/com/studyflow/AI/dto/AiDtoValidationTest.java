
package com.studyflow.AI.dto;

import com.studyflow.AI.dto.chat.MaterialQuestionRequest;
import com.studyflow.AI.dto.chat.SendMessageRequest;
import com.studyflow.AI.dto.flashcard.GenerateFlashcardsRequest;
import com.studyflow.AI.dto.quiz.GenerateAdaptiveQuizRequest;
import com.studyflow.AI.dto.quiz.SubmitAnswerRequest;
import com.studyflow.AI.dto.tutor.TutorRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AiDtoValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    @Test
    @DisplayName("DTOs de IA: aceita mensagem dentro do limite")
    void validMessage() {
        assertThat(validator.validate(
                new SendMessageRequest("Explique o tópico")
        )).isEmpty();
    }

    @Test
    @DisplayName("DTOs de IA: rejeita mensagem em branco e acima de 4000 caracteres")
    void invalidMessage() {
        assertThat(validator.validate(
                new SendMessageRequest("  ")
        )).isNotEmpty();

        assertThat(validator.validate(
                new SendMessageRequest("x".repeat(4001))
        )).isNotEmpty();
    }

    @Test
    @DisplayName("DTOs de IA: rejeita pergunta em branco e acima de 2000 caracteres")
    void invalidMaterialQuestion() {
        assertThat(validator.validate(
                new MaterialQuestionRequest(" ")
        )).isNotEmpty();

        assertThat(validator.validate(
                new MaterialQuestionRequest("x".repeat(2001))
        )).isNotEmpty();
    }

    @Test
    @DisplayName("DTOs de IA: aceita respostas A a D sem diferenciar maiúsculas")
    void validAnswers() {
        for (String answer : new String[]{"A", "b", "C", "d"}) {
            assertThat(validator.validate(
                    new SubmitAnswerRequest(answer)
            )).isEmpty();
        }
    }

    @Test
    @DisplayName("DTOs de IA: rejeita resposta fora de A a D")
    void invalidAnswers() {
        for (String answer : new String[]{null, "", " ", "E", "AB"}) {
            assertThat(validator.validate(
                    new SubmitAnswerRequest(answer)
            )).isNotEmpty();
        }
    }

    @Test
    @DisplayName("DTOs de IA: permite quantidade nula e valida limites do quiz adaptativo")
    void adaptiveQuizQuantityAndDifficulty() {
        assertThat(validator.validate(
                new GenerateAdaptiveQuizRequest(null, null)
        )).isEmpty();

        assertThat(validator.validate(
                new GenerateAdaptiveQuizRequest(1, "easy")
        )).isEmpty();

        assertThat(validator.validate(
                new GenerateAdaptiveQuizRequest(20, "HARD")
        )).isEmpty();

        assertThat(validator.validate(
                new GenerateAdaptiveQuizRequest(0, "MEDIUM")
        )).isNotEmpty();

        assertThat(validator.validate(
                new GenerateAdaptiveQuizRequest(21, "MEDIUM")
        )).isNotEmpty();

        assertThat(validator.validate(
                new GenerateAdaptiveQuizRequest(5, "EXPERT")
        )).isNotEmpty();
    }

    @Test
    @DisplayName("DTOs de IA: permite quantidade nula e valida limites de flashcards")
    void flashcardQuantity() {
        assertThat(validator.validate(
                new GenerateFlashcardsRequest(null)
        )).isEmpty();

        assertThat(validator.validate(
                new GenerateFlashcardsRequest(1)
        )).isEmpty();

        assertThat(validator.validate(
                new GenerateFlashcardsRequest(30)
        )).isEmpty();

        assertThat(validator.validate(
                new GenerateFlashcardsRequest(0)
        )).isNotEmpty();

        assertThat(validator.validate(
                new GenerateFlashcardsRequest(31)
        )).isNotEmpty();
    }

    @Test
    @DisplayName("DTOs de IA: exige userId, subjectId e mensagem do tutor")
    void tutorRequest() {
        assertThat(validator.validate(
                new TutorRequest(1L, 2L, "Ajude-me")
        )).isEmpty();

        assertThat(validator.validate(
                new TutorRequest(null, 2L, "Ajude-me")
        )).isNotEmpty();

        assertThat(validator.validate(
                new TutorRequest(1L, null, "Ajude-me")
        )).isNotEmpty();

        assertThat(validator.validate(
                new TutorRequest(1L, 2L, " ")
        )).isNotEmpty();
    }
}
