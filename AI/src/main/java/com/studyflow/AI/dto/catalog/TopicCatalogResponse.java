package com.studyflow.AI.dto.catalog;

import com.studyflow.AI.dto.practice.DifficultyCounts;

public record TopicCatalogResponse(

        Long id,

        String name,

        DifficultyCounts available

) {
}