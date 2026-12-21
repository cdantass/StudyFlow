
package com.studyflow.AI.service;

import com.studyflow.AI.dto.analytics.TopicPerformanceResponse;
import com.studyflow.AI.entity.StudyProfile;
import com.studyflow.AI.entity.Subject;
import com.studyflow.AI.entity.User;
import com.studyflow.AI.infra.exception.NotFoundException;
import com.studyflow.AI.repository.StudyProfileRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StudyProfileServiceTest {

    @Mock
    private StudyProfileRepository repository;

    @Mock
    private SubjectOwnershipService ownershipService;

    @Mock
    private StudyAnalyticsService analyticsService;

    @InjectMocks
    private StudyProfileService service;

    @Test
    @DisplayName("StudyProfileService: cria perfil com métricas zeradas quando não há tentativas")
    void emptyPerformance() {
        User user = new User();
        user.setId(7L);

        when(ownershipService.validateOwner(9L))
                .thenReturn(new Subject(9L, user, "Java"));

        when(analyticsService.analyze(9L))
                .thenReturn(List.of());

        when(repository.findByUserIdAndSubjectId(7L, 9L))
                .thenReturn(Optional.empty());

        var response = service.generate(7L, 9L);

        assertThat(response.totalQuestions()).isZero();
        assertThat(response.totalCorrectAnswers()).isZero();
        assertThat(response.overallAccuracy()).isEqualTo(0.0);
        assertThat(response.strongestTopic()).isNull();
        assertThat(response.weakestTopic()).isNull();

        ArgumentCaptor<StudyProfile> captor =
                ArgumentCaptor.forClass(StudyProfile.class);

        verify(repository).save(captor.capture());

        assertThat(captor.getValue().getUser()).isSameAs(user);
        assertThat(captor.getValue().getOverallAccuracy()).isEqualTo(0.0);
    }

    @Test
    @DisplayName("StudyProfileService: soma tentativas e preserva tópicos de menor e maior desempenho")
    void normalPerformance() {
        User user = new User();
        user.setId(7L);

        StudyProfile existing = new StudyProfile();

        when(ownershipService.validateOwner(9L))
                .thenReturn(new Subject(9L, user, "Java"));

        when(analyticsService.analyze(9L))
                .thenReturn(List.of(
                        new TopicPerformanceResponse(
                                "Java", 4, 1, 25.0
                        ),
                        new TopicPerformanceResponse(
                                "SQL", 6, 5, 83.3333333333
                        )
                ));

        when(repository.findByUserIdAndSubjectId(7L, 9L))
                .thenReturn(Optional.of(existing));

        var response = service.generate(7L, 9L);

        assertThat(response.totalQuestions()).isEqualTo(10);
        assertThat(response.totalCorrectAnswers()).isEqualTo(6);
        assertThat(response.overallAccuracy()).isEqualTo(60.0);
        assertThat(response.weakestTopic()).isEqualTo("Java");
        assertThat(response.strongestTopic()).isEqualTo("SQL");

        assertThat(existing.getTotalQuestions()).isEqualTo(10);
        assertThat(existing.getTotalCorrectAnswers()).isEqualTo(6);
    }

    @Test
    @DisplayName("StudyProfileService: lança NotFound quando a disciplina é de outro usuário")
    void userNotFound() {
        User owner = new User();
        owner.setId(7L);
        when(ownershipService.validateOwner(9L))
                .thenReturn(new Subject(9L, owner, "Java"));

        assertThatThrownBy(() ->
                service.generate(404L, 9L)
        )
                .isInstanceOf(NotFoundException.class)
                .hasMessage("User not found");

        verifyNoInteractions(analyticsService, repository);
    }
}
