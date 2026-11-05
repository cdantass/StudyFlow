package com.studyflow.AI.controller;

import com.studyflow.AI.dto.quiz.GenerateAdaptiveQuizRequest;
import com.studyflow.AI.dto.quiz.QuizAnswerResponse;
import com.studyflow.AI.dto.quiz.QuizResultResponse;
import com.studyflow.AI.dto.quiz.SubmitAnswerRequest;
import com.studyflow.AI.service.AdaptiveQuizService;
import com.studyflow.AI.service.QuizService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/quiz")
public class QuizController {

    private final QuizService quizService;

    private final AdaptiveQuizService adaptiveQuizService;

    /**
     * Gera um quiz adaptativo com base
     * nas dificuldades do usuário.
     */
    @PostMapping("/subjects/{subjectId}/adaptive")
    @ResponseStatus(HttpStatus.CREATED)
    public Long generateAdaptiveQuiz(
            @PathVariable Long subjectId,
            @RequestBody GenerateAdaptiveQuizRequest request
    ) {

        return adaptiveQuizService.generateAdaptiveQuiz(
                subjectId,
                request
        );
    }

    /**
     * Usuário responde uma questão.
     * Se errar, retorna explicação gerada por IA.
     */
    @PostMapping("/questions/{questionId}/answer")
    public QuizAnswerResponse submitAnswer(
            @PathVariable Long questionId,
            @RequestBody SubmitAnswerRequest request
    ) {

        return quizService.submitAnswer(
                questionId,
                request
        );
    }

    /**
     * Resultado final da sessão.
     */
    @GetMapping("/sessions/{sessionId}/result")
    public QuizResultResponse getResult(
            @PathVariable Long sessionId
    ) {

        return quizService.getResult(
                sessionId
        );
    }
}