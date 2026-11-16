package com.studyflow.AI.mapper;

import com.studyflow.AI.dto.study.FavoriteItemResponse;
import com.studyflow.AI.dto.study.FeedbackAlternativeResponse;
import com.studyflow.AI.dto.study.QuestionFeedbackResponse;
import com.studyflow.AI.dto.study.ReportResponse;
import com.studyflow.AI.dto.study.ReviewItemResponse;
import com.studyflow.AI.dto.study.SolutionResponse;
import com.studyflow.AI.entity.FavoriteQuestion;
import com.studyflow.AI.entity.Question;
import com.studyflow.AI.entity.QuestionReport;
import com.studyflow.AI.entity.QuestionReview;
import com.studyflow.AI.entity.QuestionSolution;

public final class StudyMapper {

    private static final int PREVIEW_LENGTH = 160;

    private StudyMapper() {
    }

    /** Trecho do enunciado em uma linha, com no máximo 160 caracteres. */
    public static String preview(String text) {

        if (text == null) {
            return "";
        }

        String normalized = text.replaceAll("\\s+", " ").trim();

        return normalized.length() <= PREVIEW_LENGTH
                ? normalized
                : normalized.substring(0, PREVIEW_LENGTH - 1).trim() + "…";
    }

    /** Exige a questão carregada (dentro de transação). */
    public static FavoriteItemResponse toFavoriteItem(FavoriteQuestion favorite) {

        Question question = favorite.getQuestion();

        return new FavoriteItemResponse(
                question.getId(),
                question.getArea(),
                question.getDifficulty(),
                preview(question.getStatement()),
                favorite.getCreatedAt()
        );
    }

    /** Exige a questão carregada (dentro de transação). */
    public static ReviewItemResponse toReviewItem(QuestionReview review) {

        Question question = review.getQuestion();

        return new ReviewItemResponse(
                question.getId(),
                question.getArea(),
                question.getDifficulty(),
                preview(question.getStatement()),
                review.getStatus(),
                review.getWrongCount(),
                review.getLastWrongAt(),
                review.getReviewedAt()
        );
    }

    public static ReportResponse toReport(QuestionReport report) {

        return new ReportResponse(
                report.getId(),
                report.getQuestion().getId(),
                report.getReason(),
                report.getComment(),
                report.getStatus(),
                report.getAdminResponse(),
                report.getCreatedAt(),
                report.getHandledAt()
        );
    }

    /** Exige a questão carregada com alternativas (dentro de transação). */
    public static QuestionFeedbackResponse toFeedback(Question question, QuestionSolution solution) {

        return new QuestionFeedbackResponse(
                question.getId(),
                question.getArea(),
                question.getDifficulty(),
                question.getSupportText(),
                question.getStatement(),
                question.getMedia().stream().map(QuestionMapper::toMedia).toList(),
                question.getAlternatives().stream()
                        .map(alternative -> new FeedbackAlternativeResponse(
                                alternative.getLabel(),
                                alternative.getText(),
                                alternative.getExplanation()
                        ))
                        .toList(),
                question.getCorrectLabel(),
                solution == null
                        ? null
                        : new SolutionResponse(
                        solution.getSummary(),
                        solution.getFullText(),
                        solution.getCorrectExplanation()
                )
        );
    }
}