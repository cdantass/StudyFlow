package com.studyflow.AI.controller;

import com.studyflow.AI.dto.quiz.FollowUpQuestionResponse;
import com.studyflow.AI.service.FollowUpQuestionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/quiz")
public class FollowUpQuestionController {

    private final FollowUpQuestionService service;

    @PostMapping("/follow-up/{questionId}")
    public FollowUpQuestionResponse generate(
            @PathVariable Long questionId
    ) {

        return service.generate(
                questionId
        );
    }
}