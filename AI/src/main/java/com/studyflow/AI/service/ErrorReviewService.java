package com.studyflow.AI.service;

import com.studyflow.AI.dto.common.PageParams;
import com.studyflow.AI.dto.common.PageResponse;
import com.studyflow.AI.dto.study.QuestionFeedbackResponse;
import com.studyflow.AI.dto.study.ReviewItemResponse;
import com.studyflow.AI.entity.Question;
import com.studyflow.AI.entity.QuestionReview;
import com.studyflow.AI.entity.QuestionSolution;
import com.studyflow.AI.entity.User;
import com.studyflow.AI.entity.enums.AttemptStatus;
import com.studyflow.AI.entity.enums.ReviewStatus;
import com.studyflow.AI.infra.exception.BusinessException;
import com.studyflow.AI.infra.exception.NotFoundException;
import com.studyflow.AI.mapper.StudyMapper;
import com.studyflow.AI.repository.AttemptQuestionRepository;
import com.studyflow.AI.repository.QuestionRepository;
import com.studyflow.AI.repository.QuestionReviewRepository;
import com.studyflow.AI.repository.QuestionSolutionRepository;
import com.studyflow.AI.security.CurrentUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Caderno de erros: questões que o aluno errou em tentativas finalizadas. */
@Service
@RequiredArgsConstructor
public class ErrorReviewService {

    private final CurrentUserService currentUserService;

    private final QuestionReviewRepository questionReviewRepository;

    private final AttemptQuestionRepository attemptQuestionRepository;

    private final QuestionRepository questionRepository;

    private final QuestionSolutionRepository questionSolutionRepository;

    /**
     * Chamado na finalização da tentativa, dentro da mesma transação.
     * Questão nova entra como PENDING; questão já conhecida soma o erro e volta a PENDING.
     */
    @Transactional
    public void recordWrongAnswers(User user, Long attemptId, List<Question> wrongQuestions, Instant now) {

        if (wrongQuestions.isEmpty()) {
            return;
        }

        List<Long> questionIds = wrongQuestions.stream().map(Question::getId).toList();

        Map<Long, QuestionReview> existing = questionReviewRepository
                .findByUserIdAndQuestionIdIn(user.getId(), questionIds)
                .stream()
                .collect(Collectors.toMap(
                        review -> review.getQuestion().getId(),
                        Function.identity()
                ));

        List<QuestionReview> toSave = new ArrayList<>(wrongQuestions.size());

        for (Question question : wrongQuestions) {

            QuestionReview review = existing.get(question.getId());

            if (review == null) {

                review = new QuestionReview();
                review.setUser(user);
                review.setQuestion(question);
                review.setWrongCount(1);
                review.setFirstWrongAt(now);

            } else {

                review.setWrongCount(review.getWrongCount() + 1);
                review.setReviewedAt(null);
            }

            review.setStatus(ReviewStatus.PENDING);
            review.setLastWrongAt(now);
            review.setLastAttemptId(attemptId);

            toSave.add(review);
        }

        questionReviewRepository.saveAll(toSave);
    }

    /** Lista o caderno de erros. Sem filtro, mostra as pendentes. */
    @Transactional(readOnly = true)
    public PageResponse<ReviewItemResponse> list(ReviewStatus status, int page, int size) {

        User user = currentUserService.getCurrentUser();

        Page<QuestionReview> result = questionReviewRepository.findByUserIdAndStatusOrderByLastWrongAtDesc(
                user.getId(),
                status == null ? ReviewStatus.PENDING : status,
                PageParams.of(page, size)
        );

        return PageResponse.of(
                result,
                result.getContent().stream().map(StudyMapper::toReviewItem).toList()
        );
    }

    /** Marca a questão como revisada. Idempotente. */
    @Transactional
    public ReviewItemResponse markReviewed(Long questionId) {

        User user = currentUserService.getCurrentUser();

        QuestionReview review = questionReviewRepository
                .findByUserIdAndQuestionId(user.getId(), questionId)
                .orElseThrow(() -> new NotFoundException("Review not found"));

        if (review.getStatus() != ReviewStatus.REVIEWED) {
            review.setStatus(ReviewStatus.REVIEWED);
            review.setReviewedAt(Instant.now());
            questionReviewRepository.save(review);
        }

        return StudyMapper.toReviewItem(review);
    }

    /** Gabarito e explicações: só para questão de tentativa finalizada do aluno. */
    @Transactional(readOnly = true)
    public QuestionFeedbackResponse feedback(Long questionId) {

        User user = currentUserService.getCurrentUser();

        if (!attemptQuestionRepository.existsByAttemptUserIdAndQuestionIdAndAttemptStatus(
                user.getId(), questionId, AttemptStatus.FINISHED)) {

            if (attemptQuestionRepository.existsByAttemptUserIdAndQuestionId(user.getId(), questionId)) {
                throw new BusinessException(
                        HttpStatus.CONFLICT,
                        "QUESTION_NOT_REVEALED",
                        "Finish the attempt to see the answer key and explanations",
                        Map.of("questionId", questionId)
                );
            }

            throw new NotFoundException("Question not found");
        }

        Question question = questionRepository.findWithAlternativesById(questionId)
                .orElseThrow(() -> new NotFoundException("Question not found"));

        QuestionSolution solution = questionSolutionRepository.findByQuestionId(questionId).orElse(null);

        return StudyMapper.toFeedback(question, solution);
    }
}