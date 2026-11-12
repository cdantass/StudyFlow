package com.studyflow.AI.service;

import com.studyflow.AI.dto.analytics.TopicPerformanceResponse;
import com.studyflow.AI.entity.QuizAttempt;
import com.studyflow.AI.entity.Subject;
import com.studyflow.AI.repository.QuizAttemptRepository;
import com.studyflow.AI.service.SubjectOwnershipService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StudyAnalyticsService {

    private final QuizAttemptRepository repository;

    private final SubjectOwnershipService ownershipService;

    public List<TopicPerformanceResponse> analyze(
            Long subjectId
    ) {

        Subject subject =
                ownershipService.validateOwner(
                        subjectId
                );

        List<QuizAttempt> attempts =
                repository
                        .findAllByQuestionSessionSubjectId(
                                subject.getId()
                        );

        Map<String, List<QuizAttempt>> grouped =
                attempts.stream()
                        .collect(
                                Collectors.groupingBy(
                                        attempt ->
                                                attempt.getQuestion()
                                                        .getTopic()
                                )
                        );

        return grouped.entrySet()
                .stream()
                .map(entry -> {

                    int total =
                            entry.getValue()
                                    .size();

                    int correct =
                            (int)
                                    entry.getValue()
                                            .stream()
                                            .filter(
                                                    QuizAttempt::getCorrect
                                            )
                                            .count();

                    double accuracy =
                            total == 0
                                    ? 0
                                    : correct * 100.0 / total;

                    return new TopicPerformanceResponse(
                            entry.getKey(),
                            total,
                            correct,
                            accuracy
                    );
                })
                .sorted(
                        Comparator.comparingDouble(
                                TopicPerformanceResponse::accuracy
                        )
                )
                .toList();
    }

    public List<TopicPerformanceResponse> getWeaknesses(
            Long subjectId
    ) {

        return analyze(subjectId)
                .stream()
                .filter(
                        topic -> topic.accuracy() < 60
                )
                .toList();
    }

    public List<TopicPerformanceResponse> getStrengths(
            Long subjectId
    ) {

        return analyze(subjectId)
                .stream()
                .filter(
                        topic -> topic.accuracy() >= 80
                )
                .toList();
    }
}