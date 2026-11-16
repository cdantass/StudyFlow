package com.studyflow.AI.dto.practice;

import com.studyflow.AI.entity.enums.MediaKind;
import com.studyflow.AI.entity.enums.MediaPlacement;

public record MediaResponse(

        Long id,

        MediaKind kind,

        MediaPlacement placement,

        String alternativeLabel,

        String url,

        String altText

) {
}