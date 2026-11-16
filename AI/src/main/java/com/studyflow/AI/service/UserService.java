package com.studyflow.AI.service;

import com.studyflow.AI.dto.users.RegisterRequest;
import com.studyflow.AI.dto.users.UserResponse;
import com.studyflow.AI.entity.User;
import com.studyflow.AI.entity.enums.UserRole;
import com.studyflow.AI.infra.exception.ConflictException;
import com.studyflow.AI.infra.exception.NotFoundException;
import com.studyflow.AI.repository.UserRepository;
import com.studyflow.AI.security.CurrentUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUserService currentUserService;

    @Transactional
    public UserResponse register(RegisterRequest dto) {

        String email = dto.email().trim();

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Email already registered");
        }

        User user = new User(dto);
        user.setName(dto.name().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(dto.password()));
        // Cadastro público nunca cria administrador, independentemente do que vier no corpo.
        user.setRole(UserRole.STUDENT);
        userRepository.save(user);
        return new UserResponse(user);
    }

    public UserResponse me() {
        return new UserResponse(currentUserService.getCurrentUser());
    }

    public UserResponse findById(Long id) {
        return new UserResponse(requireSelf(id));
    }

    @Transactional
    public void delete(Long id) {
        User user = requireSelf(id);
        user.setActive(false);
        userRepository.save(user);
    }

    private User requireSelf(Long id) {
        User current = currentUserService.getCurrentUser();

        if (!current.getId().equals(id)) {
            throw new NotFoundException("User not found");
        }
        return current;
    }
}