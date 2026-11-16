package com.studyflow.AI.dto.catalog;

import com.studyflow.AI.entity.enums.EnemArea;

import java.util.List;

public record DisciplineCatalogResponse(

        Long id,

        String name,

        EnemArea area,

        List<TopicCatalogResponse> topics

) {
}