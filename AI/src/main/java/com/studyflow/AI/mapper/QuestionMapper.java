package com.studyflow.AI.mapper;

import com.studyflow.AI.dto.practice.AlternativeResponse;
import com.studyflow.AI.dto.practice.AttemptQuestionResponse;
import com.studyflow.AI.dto.practice.MediaResponse;
import com.studyflow.AI.entity.AttemptQuestion;
import com.studyflow.AI.entity.Question;
import com.studyflow.AI.entity.QuestionMedia;

import java.util.List;

public final class QuestionMapper {

    private static final String MEDIA_PATH = "/media/";

    private QuestionMapper() {
    }

    /**
     * Questão como o aluno a vê durante a tentativa. Só copia campos públicos:
     * nunca correctLabel, explicações, resolução nem status.
     * Exige a questão carregada com alternativas (dentro de transação).
     */
    public static AttemptQuestionResponse toAttemptQuestion(
            AttemptQuestion attemptQuestion,
            int total,
            String selectedLabel,
            boolean favorite
    ) {

        Question question = attemptQuestion.getQuestion();

        List<AlternativeResponse> alternatives = question.getAlternatives().stream()
                .map(alternative -> new AlternativeResponse(alternative.getLabel(), alternative.getText()))
                .toList();

        List<MediaResponse> media = question.getMedia().stream()
                .map(QuestionMapper::toMedia)
                .toList();

        return new AttemptQuestionResponse(
                attemptQuestion.getPosition(),
                total,
                question.getId(),
                question.getArea(),
                attemptQuestion.getDifficultySnapshot(),
                question.getSupportText(),
                question.getStatement(),
                media,
                alternatives,
                selectedLabel,
                favorite
        );
    }

    public static MediaResponse toMedia(QuestionMedia media) {

        return new MediaResponse(
                media.getId(),
                media.getKind(),
                media.getPlacement(),
                media.getAlternativeLabel(),
                MEDIA_PATH + media.getStorageKey(),
                media.getAltText()
        );
    }
}