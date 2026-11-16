package com.studyflow.AI.controller;

import com.studyflow.AI.dto.practice.AttemptQuestionResponse;
import com.studyflow.AI.dto.practice.AttemptResultResponse;
import com.studyflow.AI.dto.practice.AttemptStateResponse;
import com.studyflow.AI.dto.practice.CreateAttemptRequest;
import com.studyflow.AI.dto.practice.PracticeAvailabilityResponse;
import com.studyflow.AI.dto.practice.SaveAnswerRequest;
import com.studyflow.AI.dto.practice.SaveAnswerResponse;
import com.studyflow.AI.service.AttemptExecutionService;
import com.studyflow.AI.service.PracticeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.studyflow.AI.dto.common.PageResponse;
import com.studyflow.AI.dto.practice.AttemptSummaryResponse;
import com.studyflow.AI.service.AttemptResultService;

@RestController
@RequiredArgsConstructor
@RequestMapping("/practice")
public class PracticeController {

    private final PracticeService practiceService;

    private final AttemptExecutionService executionService;

    private final AttemptResultService resultService;

    @PostMapping("/availability")
    public PracticeAvailabilityResponse availability(
            @Valid @RequestBody CreateAttemptRequest request
    ) {

        return practiceService.checkAvailability(request);
    }

    @PostMapping("/attempts")
    @ResponseStatus(HttpStatus.CREATED)
    public AttemptStateResponse create(
            @Valid @RequestBody CreateAttemptRequest request
    ) {

        return practiceService.createAttempt(request);
    }

    // ---- Bloco 4: execução ----

    /** 200 com o estado da tentativa ativa, ou 204 quando o aluno não tem nenhuma. */
    @GetMapping("/attempts/active")
    public ResponseEntity<AttemptStateResponse> active() {

        return executionService.findActive()
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @GetMapping("/attempts/{attemptId}")
    public AttemptStateResponse state(
            @PathVariable Long attemptId
    ) {

        return executionService.getState(attemptId);
    }

    @GetMapping("/attempts/{attemptId}/questions/{position}")
    public AttemptQuestionResponse question(
            @PathVariable Long attemptId,
            @PathVariable int position
    ) {

        return executionService.getQuestion(attemptId, position);
    }

    @PutMapping("/attempts/{attemptId}/questions/{position}/answer")
    public SaveAnswerResponse saveAnswer(
            @PathVariable Long attemptId,
            @PathVariable int position,
            @Valid @RequestBody SaveAnswerRequest request
    ) {

        return executionService.saveAnswer(attemptId, position, request);
    }

    @PostMapping("/attempts/{attemptId}/pause")
    public AttemptStateResponse pause(
            @PathVariable Long attemptId
    ) {

        return executionService.pause(attemptId);
    }

    @PostMapping("/attempts/{attemptId}/resume")
    public AttemptStateResponse resume(
            @PathVariable Long attemptId
    ) {

        return executionService.resume(attemptId);
    }

    @PostMapping("/attempts/{attemptId}/finish")
    public AttemptResultResponse finish(
            @PathVariable Long attemptId
    ) {

        return executionService.finish(attemptId);
    }

    @PostMapping("/attempts/{attemptId}/abandon")
    public AttemptStateResponse abandon(
            @PathVariable Long attemptId
    ) {

        return executionService.abandon(attemptId);
    }

    @GetMapping("/attempts/{attemptId}/result")
    public AttemptResultResponse result(
            @PathVariable Long attemptId
    ) {

        return resultService.getResult(attemptId);
    }

    @GetMapping("/attempts/history")
    public PageResponse<AttemptSummaryResponse> history(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {

        return resultService.history(page, size);
    }
}