package com.studyflow.AI.dto.study;

import com.studyflow.AI.dto.practice.MediaResponse;
import com.studyflow.AI.entity.enums.EnemArea;
import com.studyflow.AI.entity.enums.QuestionDifficulty;

import java.util.List;

/** Questão com gabarito e explicações. Só para questões de tentativas finalizadas. */
public record QuestionFeedbackResponse(
        Long questionId,
        EnemArea area,
        QuestionDifficulty difficulty,
        String supportText,
        String statement,
        List<MediaResponse> media,
        List<FeedbackAlternativeResponse> alternatives,
        String correctLabel,
        SolutionResponse solution
) {
}