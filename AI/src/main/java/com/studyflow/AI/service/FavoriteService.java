package com.studyflow.AI.service;

import com.studyflow.AI.dto.common.PageParams;
import com.studyflow.AI.dto.common.PageResponse;
import com.studyflow.AI.dto.study.FavoriteItemResponse;
import com.studyflow.AI.dto.study.FavoriteResponse;
import com.studyflow.AI.entity.FavoriteQuestion;
import com.studyflow.AI.entity.User;
import com.studyflow.AI.infra.exception.NotFoundException;
import com.studyflow.AI.mapper.StudyMapper;
import com.studyflow.AI.repository.AttemptQuestionRepository;
import com.studyflow.AI.repository.FavoriteQuestionRepository;
import com.studyflow.AI.repository.QuestionRepository;
import com.studyflow.AI.security.CurrentUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FavoriteService {

    private final CurrentUserService currentUserService;

    private final FavoriteQuestionRepository favoriteQuestionRepository;

    private final AttemptQuestionRepository attemptQuestionRepository;

    private final QuestionRepository questionRepository;

    /** Favorita uma questão que o aluno já viu em alguma tentativa. Idempotente. */
    @Transactional
    public FavoriteResponse add(Long questionId) {

        User user = currentUserService.getCurrentUser();

        if (!attemptQuestionRepository.existsByAttemptUserIdAndQuestionId(user.getId(), questionId)) {
            throw new NotFoundException("Question not found");
        }

        if (!favoriteQuestionRepository.existsByUserIdAndQuestionId(user.getId(), questionId)) {

            FavoriteQuestion favorite = new FavoriteQuestion();

            favorite.setUser(user);
            favorite.setQuestion(questionRepository.getReferenceById(questionId));

            favoriteQuestionRepository.save(favorite);
        }

        return new FavoriteResponse(questionId, true);
    }

    /** Remove o favorito. Idempotente. */
    @Transactional
    public FavoriteResponse remove(Long questionId) {

        User user = currentUserService.getCurrentUser();

        favoriteQuestionRepository.deleteByUserIdAndQuestionId(user.getId(), questionId);

        return new FavoriteResponse(questionId, false);
    }

    @Transactional(readOnly = true)
    public PageResponse<FavoriteItemResponse> list(int page, int size) {

        User user = currentUserService.getCurrentUser();

        Page<FavoriteQuestion> result = favoriteQuestionRepository
                .findByUserIdOrderByCreatedAtDesc(user.getId(), PageParams.of(page, size));

        return PageResponse.of(
                result,
                result.getContent().stream().map(StudyMapper::toFavoriteItem).toList()
        );
    }
}