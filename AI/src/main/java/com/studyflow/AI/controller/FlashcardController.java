package com.studyflow.AI.controller;

import com.studyflow.AI.dto.flashcard.FlashcardResponse;
import com.studyflow.AI.dto.flashcard.GenerateFlashcardsRequest;
import com.studyflow.AI.service.FlashcardService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/subjects/{subjectId}/flashcards")
public class FlashcardController {

    private final FlashcardService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public List<FlashcardResponse> generate(
            @PathVariable Long subjectId,
            @Valid @RequestBody GenerateFlashcardsRequest request
    ) {

        return service.generate(
                subjectId,
                request
        );
    }

    @GetMapping
    public List<FlashcardResponse> findAll(
            @PathVariable Long subjectId
    ) {

        return service.findAll(
                subjectId
        );
    }
}