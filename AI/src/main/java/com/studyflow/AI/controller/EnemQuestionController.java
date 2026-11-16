package com.studyflow.AI.controller;

import com.studyflow.AI.dto.enem.*;
import com.studyflow.AI.service.EnemQuestionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/enem/questions")
public class EnemQuestionController {

    private final EnemQuestionService service;

    @PostMapping("/practice")
    public List<QuestionResponse> generatePractice(
            @Valid
            @RequestBody
            GeneratePracticeRequest request
    ) {

        return service.generatePractice(
                request
        );
    }

    @PostMapping("/{questionId}/answer")
    public AnswerQuestionResponse answer(
            @PathVariable Long questionId,
            @Valid
            @RequestBody
            AnswerQuestionRequest request
    ) {

        return service.answer(
                questionId,
                request
        );
    }

    @GetMapping("/history")
    public List<QuestionAttemptResponse> history() {

        return service.findHistory();
    }

    @GetMapping("/mistakes")
    public List<QuestionAttemptResponse> mistakes() {

        return service.findMistakes();
    }
}