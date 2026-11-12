package com.studyflow.AI.security;

import com.studyflow.AI.dto.auth.LoginRequest;
import com.studyflow.AI.dto.auth.LoginResponse;
import com.studyflow.AI.entity.User;
import com.studyflow.AI.infra.exception.UnauthorizedException;
import com.studyflow.AI.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String INVALID = "Invalid credentials";

    private final UserRepository repository;

    private final PasswordEncoder passwordEncoder;

    private final JwtService jwtService;

    // Hash descartável para gastar o mesmo tempo de BCrypt quando o e-mail não existe.
    private volatile String dummyHash;

    public LoginResponse login(LoginRequest dto) {

        Optional<User> found = repository.findByEmailIgnoreCase(dto.email().trim());

        String hash = found.map(User::getPassword).orElseGet(this::dummyHash);

        boolean passwordOk = passwordEncoder.matches(dto.password(), hash);

        if (found.isEmpty()
                || !passwordOk
                || !Boolean.TRUE.equals(found.get().getActive())) {
            throw new UnauthorizedException(INVALID);
        }

        return new LoginResponse(jwtService.generateToken(found.get().getEmail()));
    }

    private String dummyHash() {
        String hash = dummyHash;
        if (hash == null) {
            hash = passwordEncoder.encode("dummy-password-for-timing");
            dummyHash = hash;
        }
        return hash;
    }
}