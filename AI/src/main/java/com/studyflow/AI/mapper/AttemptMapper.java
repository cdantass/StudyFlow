package com.studyflow.AI.mapper;

import com.studyflow.AI.dto.practice.AttemptQuestionNavItem;
import com.studyflow.AI.dto.practice.AttemptStateResponse;
import com.studyflow.AI.dto.practice.TopicRefResponse;
import com.studyflow.AI.entity.Attempt;
import com.studyflow.AI.entity.AttemptQuestion;
import com.studyflow.AI.entity.Topic;
import com.studyflow.AI.service.AttemptTimeCalculator;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

public final class AttemptMapper {

    private AttemptMapper() {
    }

    public static List<AttemptQuestionNavItem> toNavItems(
            List<AttemptQuestion> questions,
            Set<Integer> answeredPositions,
            Set<Long> favoriteQuestionIds
    ) {

        return questions.stream()
                .map(question -> new AttemptQuestionNavItem(
                        question.getPosition(),
                        answeredPositions.contains(question.getPosition()),
                        favoriteQuestionIds.contains(question.getQuestion().getId())
                ))
                .toList();
    }

    /** Exige attempt.topics carregado (dentro de transação). */
    public static AttemptStateResponse toState(
            Attempt attempt,
            List<AttemptQuestionNavItem> navigation,
            Instant now
    ) {

        int answered = (int) navigation.stream()
                .filter(AttemptQuestionNavItem::answered)
                .count();

        List<TopicRefResponse> topics = attempt.getTopics().stream()
                .sorted(Comparator.comparing(Topic::getName))
                .map(topic -> new TopicRefResponse(topic.getId(), topic.getName()))
                .toList();

        return new AttemptStateResponse(
                attempt.getId(),
                attempt.getStatus(),
                attempt.getOrigin(),
                attempt.getDifficultyChoice(),
                attempt.getRequestedQuantity(),
                answered,
                now,
                attempt.getStartedAt(),
                attempt.getPausedAt(),
                attempt.getTotalPausedSeconds() == null ? 0L : attempt.getTotalPausedSeconds(),
                AttemptTimeCalculator.elapsedSeconds(attempt, now),
                topics,
                navigation
        );
    }
}