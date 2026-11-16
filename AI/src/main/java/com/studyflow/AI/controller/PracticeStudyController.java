package com.studyflow.AI.controller;

import com.studyflow.AI.dto.common.PageResponse;
import com.studyflow.AI.dto.study.CreateReportRequest;
import com.studyflow.AI.dto.study.FavoriteItemResponse;
import com.studyflow.AI.dto.study.FavoriteResponse;
import com.studyflow.AI.dto.study.QuestionFeedbackResponse;
import com.studyflow.AI.dto.study.ReportResponse;
import com.studyflow.AI.dto.study.ReviewItemResponse;
import com.studyflow.AI.entity.enums.ReviewStatus;
import com.studyflow.AI.service.ErrorReviewService;
import com.studyflow.AI.service.FavoriteService;
import com.studyflow.AI.service.ReportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/practice")
public class PracticeStudyController {

    private final FavoriteService favoriteService;

    private final ReportService reportService;

    private final ErrorReviewService errorReviewService;

    // ---- Favoritos ----

    @PutMapping("/questions/{questionId}/favorite")
    public FavoriteResponse addFavorite(@PathVariable Long questionId) {
        return favoriteService.add(questionId);
    }

    @DeleteMapping("/questions/{questionId}/favorite")
    public FavoriteResponse removeFavorite(@PathVariable Long questionId) {
        return favoriteService.remove(questionId);
    }

    @GetMapping("/favorites")
    public PageResponse<FavoriteItemResponse> favorites(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return favoriteService.list(page, size);
    }

    // ---- Contestações ----

    @PostMapping("/questions/{questionId}/reports")
    @ResponseStatus(HttpStatus.CREATED)
    public ReportResponse report(
            @PathVariable Long questionId,
            @Valid @RequestBody CreateReportRequest request
    ) {
        return reportService.create(questionId, request);
    }

    @GetMapping("/reports")
    public PageResponse<ReportResponse> myReports(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return reportService.listMine(page, size);
    }

    // ---- Caderno de erros ----

    @GetMapping("/reviews")
    public PageResponse<ReviewItemResponse> reviews(
            @RequestParam(required = false) ReviewStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return errorReviewService.list(status, page, size);
    }

    @PostMapping("/reviews/{questionId}/reviewed")
    public ReviewItemResponse markReviewed(@PathVariable Long questionId) {
        return errorReviewService.markReviewed(questionId);
    }

    @GetMapping("/questions/{questionId}/feedback")
    public QuestionFeedbackResponse feedback(@PathVariable Long questionId) {
        return errorReviewService.feedback(questionId);
    }
}