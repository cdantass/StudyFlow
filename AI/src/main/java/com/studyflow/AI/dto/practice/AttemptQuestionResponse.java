package com.studyflow.AI.dto.practice;

import com.studyflow.AI.entity.enums.EnemArea;
import com.studyflow.AI.entity.enums.QuestionDifficulty;

import java.util.List;

/** Questão exibida durante a tentativa. Não contém gabarito, resolução nem status. */
public record AttemptQuestionResponse(

        int position,

        int total,

        Long questionId,

        EnemArea area,

        QuestionDifficulty difficulty,

        String supportText,

        String statement,

        List<MediaResponse> media,

        List<AlternativeResponse> alternatives,

        String selectedLabel,

        boolean favorite

) {
}