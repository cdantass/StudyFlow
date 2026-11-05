package com.studyflow.AI.controller;

import com.studyflow.AI.dto.quiz.GenerateAdaptiveQuizRequest;
import com.studyflow.AI.service.AdaptiveQuizService;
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
    public Long generate(
            @PathVariable Long subjectId,
            @RequestBody GenerateAdaptiveQuizRequest request
    ) {

        return service.generateAdaptiveQuiz(
                subjectId,
                request
        );
    }
}