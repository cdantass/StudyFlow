package com.studyflow.AI.service;

import com.studyflow.AI.dto.common.PageResponse;
import com.studyflow.AI.dto.study.FavoriteItemResponse;
import com.studyflow.AI.dto.study.FavoriteResponse;
import com.studyflow.AI.entity.FavoriteQuestion;
import com.studyflow.AI.entity.Question;
import com.studyflow.AI.entity.User;
import com.studyflow.AI.infra.exception.NotFoundException;
import com.studyflow.AI.repository.AttemptQuestionRepository;
import com.studyflow.AI.repository.FavoriteQuestionRepository;
import com.studyflow.AI.repository.QuestionRepository;
import com.studyflow.AI.security.CurrentUserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FavoriteServiceTest {

    @Mock
    private CurrentUserService currentUserService;

    @Mock
    private FavoriteQuestionRepository favoriteQuestionRepository;

    @Mock
    private AttemptQuestionRepository attemptQuestionRepository;

    @Mock
    private QuestionRepository questionRepository;

    @InjectMocks
    private FavoriteService service;

    private User user;

    @BeforeEach
    void setUp() {

        user = new User(1L, "Student", "student@test.com", "password", true);

        lenient().when(currentUserService.getCurrentUser()).thenReturn(user);
    }

    @Test
    @DisplayName("Não favorita questão que o aluno nunca viu")
    void shouldRejectQuestionNeverSeen() {

        when(attemptQuestionRepository.existsByAttemptUserIdAndQuestionId(1L, 5L)).thenReturn(false);

        assertThatThrownBy(() -> service.add(5L)).isInstanceOf(NotFoundException.class);

        verify(favoriteQuestionRepository, never()).save(any());
    }

    @Test
    @DisplayName("Favorita uma questão vista")
    void shouldAddFavorite() {

        Question question = new Question();
        question.setId(5L);

        when(attemptQuestionRepository.existsByAttemptUserIdAndQuestionId(1L, 5L)).thenReturn(true);
        when(favoriteQuestionRepository.existsByUserIdAndQuestionId(1L, 5L)).thenReturn(false);
        when(questionRepository.getReferenceById(5L)).thenReturn(question);

        FavoriteResponse response = service.add(5L);

        ArgumentCaptor<FavoriteQuestion> captor = ArgumentCaptor.forClass(FavoriteQuestion.class);

        verify(favoriteQuestionRepository).save(captor.capture());

        assertThat(captor.getValue().getUser()).isSameAs(user);
        assertThat(captor.getValue().getQuestion()).isSameAs(question);
        assertThat(response.favorite()).isTrue();
    }

    @Test
    @DisplayName("Favoritar de novo é idempotente")
    void shouldBeIdempotentWhenAlreadyFavorite() {

        when(attemptQuestionRepository.existsByAttemptUserIdAndQuestionId(1L, 5L)).thenReturn(true);
        when(favoriteQuestionRepository.existsByUserIdAndQuestionId(1L, 5L)).thenReturn(true);

        FavoriteResponse response = service.add(5L);

        assertThat(response.favorite()).isTrue();

        verify(favoriteQuestionRepository, never()).save(any());
    }

    @Test
    @DisplayName("Desfavorita removendo o registro do aluno")
    void shouldRemoveFavorite() {

        FavoriteResponse response = service.remove(5L);

        verify(favoriteQuestionRepository).deleteByUserIdAndQuestionId(1L, 5L);

        assertThat(response.favorite()).isFalse();
    }

    @Test
    @DisplayName("Lista favoritos com prévia limitada do enunciado")
    void shouldListFavoritesWithPreview() {

        Question question = new Question();
        question.setId(5L);
        question.setStatement("x".repeat(300));

        FavoriteQuestion favorite = new FavoriteQuestion();
        favorite.setQuestion(question);
        favorite.setCreatedAt(Instant.now());

        when(favoriteQuestionRepository.findByUserIdOrderByCreatedAtDesc(eq(1L), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(favorite), PageRequest.of(0, 10), 1));

        PageResponse<FavoriteItemResponse> page = service.list(0, 10);

        assertThat(page.totalElements()).isEqualTo(1);
        assertThat(page.content().get(0).questionId()).isEqualTo(5L);
        assertThat(page.content().get(0).preview()).hasSize(160);
    }
}