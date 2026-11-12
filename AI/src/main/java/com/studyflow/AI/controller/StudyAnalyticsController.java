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

    private final StudyAnalyticsService service;

    @GetMapping
    public List<TopicPerformanceResponse> analyze(
            @PathVariable Long subjectId
    ) {

        return service.analyze(
                subjectId
        );
    }

    @GetMapping("/weaknesses")
    public List<TopicPerformanceResponse> weaknesses(
            @PathVariable Long subjectId
    ) {

        return service.getWeaknesses(
                subjectId
        );
    }

    @GetMapping("/strengths")
    public List<TopicPerformanceResponse> strengths(
            @PathVariable Long subjectId
    ) {

        return service.getStrengths(
                subjectId
        );
    }
}