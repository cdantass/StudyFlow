package com.studyflow.AI.controller;

import com.studyflow.AI.dto.tutor.TutorRequest;
import com.studyflow.AI.dto.tutor.TutorResponse;
import com.studyflow.AI.service.TutorService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/tutor")
public class TutorController {

    private final TutorService service;

    @PostMapping
    public TutorResponse process(
            @Valid @RequestBody TutorRequest request
    ) {

        return service.process(
                request
        );
    }
}