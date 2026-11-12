package com.studyflow.AI.controller;

import com.studyflow.AI.dto.quiz.GenerateAdaptiveQuizRequest;
import com.studyflow.AI.dto.quiz.QuizSessionResponse;
import com.studyflow.AI.service.AdaptiveQuizService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/subjects/{subjectId}/adaptive-quiz")
public class AdaptiveQuizController {

    private final AdaptiveQuizService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public QuizSessionResponse generate(
            @PathVariable Long subjectId,
            @Valid @RequestBody GenerateAdaptiveQuizRequest request
    ) {

        return service.generateAdaptiveQuiz(
                subjectId,
                request
        );
    }

    @GetMapping("/{sessionId}")
    public QuizSessionResponse getSession(
            @PathVariable Long sessionId
    ) {

        return service.getSession(
                sessionId
        );
    }
}