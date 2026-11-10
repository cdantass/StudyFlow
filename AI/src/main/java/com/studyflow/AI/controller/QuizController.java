package com.studyflow.AI.controller;

import com.studyflow.AI.dto.quiz.QuizAnswerResponse;
import com.studyflow.AI.dto.quiz.QuizResultResponse;
import com.studyflow.AI.dto.quiz.QuizSessionResponse;
import com.studyflow.AI.dto.quiz.SubmitAnswerRequest;
import com.studyflow.AI.service.AdaptiveQuizService;
import com.studyflow.AI.service.QuizService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/quiz")
public class QuizController {

    private final QuizService quizService;
    private final AdaptiveQuizService adaptiveQuizService;

    @PostMapping("/questions/{questionId}/answer")
    public QuizAnswerResponse submitAnswer(
            @PathVariable Long questionId,
            @Valid @RequestBody SubmitAnswerRequest request
    ) {
        return quizService.submitAnswer(questionId, request);
    }

    @GetMapping("/sessions/{sessionId}")
    public QuizSessionResponse getSession(@PathVariable Long sessionId) {
        return adaptiveQuizService.getSession(sessionId);
    }

    @GetMapping("/sessions/{sessionId}/result")
    public QuizResultResponse getResult(@PathVariable Long sessionId) {
        return quizService.getResult(sessionId);
    }
}
