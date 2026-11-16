package com.studyflow.AI.mapper;

import com.studyflow.AI.dto.catalog.DisciplineCatalogResponse;
import com.studyflow.AI.dto.catalog.TopicCatalogResponse;
import com.studyflow.AI.dto.practice.DifficultyCounts;
import com.studyflow.AI.entity.Discipline;
import com.studyflow.AI.entity.Topic;
import com.studyflow.AI.repository.projection.TopicDifficultyCount;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class CatalogMapper {

    private CatalogMapper() {
    }

    public static Map<Long, DifficultyCounts> toCountsByTopic(List<TopicDifficultyCount> rows) {

        Map<Long, int[]> accumulator = new HashMap<>();

        for (TopicDifficultyCount row : rows) {

            if (row.getDifficulty() == null) {
                continue;
            }

            int[] counts = accumulator.computeIfAbsent(row.getTopicId(), key -> new int[3]);
            int total = row.getTotal() == null ? 0 : row.getTotal().intValue();

            switch (row.getDifficulty()) {
                case "EASY" -> counts[0] += total;
                case "MEDIUM" -> counts[1] += total;
                case "HARD" -> counts[2] += total;
                default -> {
                }
            }
        }

        Map<Long, DifficultyCounts> result = new HashMap<>();

        accumulator.forEach((topicId, counts) ->
                result.put(topicId, DifficultyCounts.of(counts[0], counts[1], counts[2])));

        return result;
    }

    public static List<DisciplineCatalogResponse> toCatalog(
            List<Discipline> disciplines,
            List<Topic> topics,
            Map<Long, DifficultyCounts> countsByTopic
    ) {

        Map<Long, List<TopicCatalogResponse>> topicsByDiscipline = new HashMap<>();

        for (Topic topic : topics) {
            topicsByDiscipline
                    .computeIfAbsent(topic.getDiscipline().getId(), key -> new ArrayList<>())
                    .add(new TopicCatalogResponse(
                            topic.getId(),
                            topic.getName(),
                            countsByTopic.getOrDefault(topic.getId(), DifficultyCounts.empty())
                    ));
        }

        return disciplines.stream()
                .map(discipline -> new DisciplineCatalogResponse(
                        discipline.getId(),
                        discipline.getName(),
                        discipline.getArea(),
                        topicsByDiscipline.getOrDefault(discipline.getId(), List.of())
                ))
                .toList();
    }
}