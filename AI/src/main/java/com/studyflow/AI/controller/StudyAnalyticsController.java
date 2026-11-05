package com.studyflow.AI.controller;

import com.studyflow.AI.dto.analytics.TopicPerformanceResponse;
import com.studyflow.AI.service.StudyAnalyticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/subjects/{subjectId}/analytics")
public class StudyAnalyticsController {

    private final StudyAnalyticsService analyticsService;

    @GetMapping
    public List<TopicPerformanceResponse> getAnalytics(
            @PathVariable Long subjectId
    ) {

        return analyticsService.analyze(
                subjectId
        );
    }

    @GetMapping("/weaknesses")
    public List<TopicPerformanceResponse> getWeaknesses(
            @PathVariable Long subjectId
    ) {

        return analyticsService.analyze(
                        subjectId
                )
                .stream()
                .filter(
                        topic -> topic.accuracy() < 60
                )
                .toList();
    }

    @GetMapping("/strengths")
    public List<TopicPerformanceResponse> getStrengths(
            @PathVariable Long subjectId
    ) {

        return analyticsService.analyze(
                        subjectId
                )
                .stream()
                .filter(
                        topic -> topic.accuracy() >= 80
                )
                .toList();
    }
}
