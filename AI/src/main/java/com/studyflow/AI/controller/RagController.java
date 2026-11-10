package com.studyflow.AI.controller;

import com.studyflow.AI.dto.chat.MaterialAnswerResponse;
import com.studyflow.AI.dto.chat.MaterialQuestionRequest;
import com.studyflow.AI.service.RagService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/materials")
public class RagController {

    private final RagService service;

    @PostMapping("/{materialId}/ask")
    public MaterialAnswerResponse ask(
            @PathVariable Long materialId,
            @Valid @RequestBody MaterialQuestionRequest request
    ) {

        return service.ask(
                materialId,
                request
        );
    }
}