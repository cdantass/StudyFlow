package com.studyflow.AI.controller;

import com.studyflow.AI.dto.summary.SummaryResponse;
import com.studyflow.AI.service.SummaryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/materials/{materialId}/summaries")
public class SummaryController {

    private final SummaryService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SummaryResponse generate(
            @PathVariable Long materialId
    ) {

        return service.generate(
                materialId
        );
    }

    @GetMapping
    public List<SummaryResponse> findAll(
            @PathVariable Long materialId
    ) {

        return service.findAll(
                materialId
        );
    }
}