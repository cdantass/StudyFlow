package com.studyflow.AI.service;

import com.studyflow.AI.dto.subject.RegisterSubject;
import com.studyflow.AI.dto.subject.SubjectResponse;
import com.studyflow.AI.dto.subject.UpdateSubject;
import com.studyflow.AI.entity.Subject;
import com.studyflow.AI.entity.User;
import com.studyflow.AI.infra.exception.NotFoundException;
import com.studyflow.AI.repository.SubjectRepository;
import com.studyflow.AI.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SubjectServiceTest {

    @Mock
    private SubjectRepository subjectRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private SubjectService subjectService;

    private User user;

    @BeforeEach
    void setUp() {
        user = new User(1L, "Ana", "ana@email.com", "123456", true);
    }

    @Test
    @DisplayName("register: cria a disciplina associada ao usuário")
    void register_createsSubjectForUser() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        SubjectResponse response = subjectService.register(1L, new RegisterSubject("Matemática"));

        ArgumentCaptor<Subject> captor = ArgumentCaptor.forClass(Subject.class);
        verify(subjectRepository).save(captor.capture());

        assertThat(captor.getValue().getTitle()).isEqualTo("Matemática");
        assertThat(captor.getValue().getUser()).isSameAs(user);
        assertThat(response.title()).isEqualTo("Matemática");
        assertThat(response.userId()).isEqualTo(1L);
    }

    @Test
    @DisplayName("register: lança NotFoundException quando o usuário não existe")
    void register_userNotFound() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> subjectService.register(99L, new RegisterSubject("Física")))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("User not found");

        verify(subjectRepository, never()).save(any());
    }

    @Test
    @DisplayName("findById: retorna a disciplina do usuário")
    void findById_returnsSubject() {
        Subject subject = new Subject(10L, user, "História");
        when(subjectRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.of(subject));

        SubjectResponse response = subjectService.findById(1L, 10L);

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.title()).isEqualTo("História");
        assertThat(response.userId()).isEqualTo(1L);
    }

    @Test
    @DisplayName("findById: lança NotFoundException quando não pertence ao usuário")
    void findById_notFound() {
        when(subjectRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> subjectService.findById(1L, 10L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Subject not found");
    }

    @Test
    @DisplayName("findAll: lista as disciplinas do usuário")
    void findAll_returnsSubjects() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(subjectRepository.findAllByUserId(1L)).thenReturn(List.of(
                new Subject(10L, user, "Matemática"),
                new Subject(11L, user, "Física")
        ));

        List<SubjectResponse> result = subjectService.findAll(1L);

        assertThat(result).extracting(SubjectResponse::title).containsExactly("Matemática", "Física");
    }

    @Test
    @DisplayName("findAll: lança NotFoundException quando o usuário não existe")
    void findAll_userNotFound() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> subjectService.findAll(99L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("User not found");

        verify(subjectRepository, never()).findAllByUserId(any());
    }

    @Test
    @DisplayName("findAll: retorna lista vazia quando o usuário não tem disciplinas")
    void findAll_empty() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(subjectRepository.findAllByUserId(1L)).thenReturn(List.of());

        assertThat(subjectService.findAll(1L)).isEmpty();
    }

    @Test
    @DisplayName("update: altera o título da disciplina")
    void update_changesTitle() {
        Subject subject = new Subject(10L, user, "Antigo");
        when(subjectRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.of(subject));

        SubjectResponse response = subjectService.update(1L, 10L, new UpdateSubject("Novo"));

        assertThat(subject.getTitle()).isEqualTo("Novo");
        assertThat(response.title()).isEqualTo("Novo");
    }

    @Test
    @DisplayName("update: lança NotFoundException quando a disciplina não existe")
    void update_notFound() {
        when(subjectRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> subjectService.update(1L, 10L, new UpdateSubject("Novo")))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Subject not found");
    }

    @Test
    @DisplayName("delete: remove a disciplina")
    void delete_removesSubject() {
        Subject subject = new Subject(10L, user, "Química");
        when(subjectRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.of(subject));

        subjectService.delete(1L, 10L);

        verify(subjectRepository).delete(subject);
    }

    @Test
    @DisplayName("delete: lança NotFoundException e não remove quando não existe")
    void delete_notFound() {
        when(subjectRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> subjectService.delete(1L, 10L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Subject not found");

        verify(subjectRepository, never()).delete(any(Subject.class));
    }
}