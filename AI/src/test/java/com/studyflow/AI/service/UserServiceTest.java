package com.studyflow.AI.service;

import com.studyflow.AI.dto.users.RegisterRequest;
import com.studyflow.AI.dto.users.UserResponse;
import com.studyflow.AI.entity.User;
import com.studyflow.AI.infra.exception.ConflictException;
import com.studyflow.AI.infra.exception.NotFoundException;
import com.studyflow.AI.repository.UserRepository;
import com.studyflow.AI.security.CurrentUserService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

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

    @Mock
    private CurrentUserService currentUserService;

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
        when(currentUserService.getCurrentUser()).thenReturn(user);

        UserResponse response = userService.findById(1L);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.name()).isEqualTo("Ana");
        assertThat(response.email()).isEqualTo("ana@email.com");
    }

    @Test
    @DisplayName("findById: não expõe outro usuário")
    void findById_otherUser() {
        when(currentUserService.getCurrentUser())
                .thenReturn(new User(1L, "Ana", "ana@email.com", "123456", true));

        assertThatThrownBy(() -> userService.findById(99L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("User not found");
    }

    @Test
    @DisplayName("register: recusa e-mail já cadastrado")
    void register_duplicatedEmail() {
        when(userRepository.existsByEmailIgnoreCase("ana@email.com")).thenReturn(true);

        assertThatThrownBy(() -> userService.register(
                new RegisterRequest("Ana", "ana@email.com", "12345678")))
                .isInstanceOf(ConflictException.class);

        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("delete: faz exclusão lógica (active = false)")
    void delete_marksUserAsInactive() {
        User user = new User(1L, "Ana", "ana@email.com", "123456", true);
        when(currentUserService.getCurrentUser()).thenReturn(user);

        userService.delete(1L);

        assertThat(user.getActive()).isFalse();
        verify(userRepository).save(user);
        verify(userRepository, never()).delete(any(User.class));
    }

    @Test
    @DisplayName("delete: não desativa a conta de outro usuário")
    void delete_otherUser() {
        when(currentUserService.getCurrentUser())
                .thenReturn(new User(1L, "Ana", "ana@email.com", "123456", true));

        assertThatThrownBy(() -> userService.delete(99L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("User not found");

        verify(userRepository, never()).save(any());
    }
}
