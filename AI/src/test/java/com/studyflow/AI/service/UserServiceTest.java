package com.studyflow.AI.service;

import com.studyflow.AI.dto.users.RegisterRequest;
import com.studyflow.AI.dto.users.UserResponse;
import com.studyflow.AI.entity.User;
import com.studyflow.AI.infra.exception.NotFoundException;
import com.studyflow.AI.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    @Test
    @DisplayName("register: salva usuário ativo com senha criptografada e retorna os dados")
    void register_savesActiveUserAndReturnsResponse() {
        RegisterRequest dto = new RegisterRequest("Ana", "ana@email.com", "123456");
        when(passwordEncoder.encode("123456")).thenReturn("hash-123456");

        UserResponse response = userService.register(dto);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();

        assertThat(saved.getName()).isEqualTo("Ana");
        assertThat(saved.getEmail()).isEqualTo("ana@email.com");
        assertThat(saved.getActive()).isTrue();

        assertThat(response.name()).isEqualTo("Ana");
        assertThat(response.email()).isEqualTo("ana@email.com");
        assertThat(response.active()).isTrue();
    }

    @Test
    @DisplayName("register: nunca grava a senha em texto puro")
    void register_doesNotStorePlainPassword() {
        RegisterRequest dto = new RegisterRequest("Ana", "ana@email.com", "123456");
        when(passwordEncoder.encode("123456")).thenReturn("hash-123456");

        userService.register(dto);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());

        assertThat(captor.getValue().getPassword())
                .isEqualTo("hash-123456")
                .isNotEqualTo("123456");
    }

    @Test
    @DisplayName("findById: retorna o usuário quando existe")
    void findById_returnsUser() {
        User user = new User(1L, "Ana", "ana@email.com", "123456", true);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        UserResponse response = userService.findById(1L);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.name()).isEqualTo("Ana");
        assertThat(response.email()).isEqualTo("ana@email.com");
    }

    @Test
    @DisplayName("findById: lança NotFoundException quando não existe")
    void findById_notFound() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.findById(99L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("User not found");
    }

    @Test
    @DisplayName("findAll: mapeia todos os usuários")
    void findAll_returnsAll() {
        when(userRepository.findAll()).thenReturn(List.of(
                new User(1L, "Ana", "ana@email.com", "123456", true),
                new User(2L, "Bia", "bia@email.com", "654321", false)
        ));

        List<UserResponse> result = userService.findAll();

        assertThat(result).hasSize(2);
        assertThat(result).extracting(UserResponse::name).containsExactly("Ana", "Bia");
        assertThat(result).extracting(UserResponse::active).containsExactly(true, false);
    }

    @Test
    @DisplayName("findAll: retorna lista vazia quando não há usuários")
    void findAll_empty() {
        when(userRepository.findAll()).thenReturn(List.of());

        assertThat(userService.findAll()).isEmpty();
    }

    @Test
    @DisplayName("delete: faz exclusão lógica (active = false)")
    void delete_marksUserAsInactive() {
        User user = new User(1L, "Ana", "ana@email.com", "123456", true);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        userService.delete(1L);

        assertThat(user.getActive()).isFalse();
        verify(userRepository).save(user);
        verify(userRepository, never()).delete(any(User.class));
    }

    @Test
    @DisplayName("delete: lança NotFoundException e não salva quando não existe")
    void delete_notFound() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.delete(99L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("User not found");

        verify(userRepository, never()).save(any());
    }
}