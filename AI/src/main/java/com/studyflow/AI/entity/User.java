package com.studyflow.AI.entity;

import com.studyflow.AI.dto.users.RegisterRequest;
import com.studyflow.AI.entity.enums.UserRole;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Getter
@Setter
@Table(name = "users")
@NoArgsConstructor
@EqualsAndHashCode(of = "id")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    @Column(unique = true)
    private String email;

    private String password;

    private Boolean active = true;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UserRole role = UserRole.STUDENT;

    // Mantido com 5 argumentos para não quebrar o código e os testes existentes.
    public User(Long id, String name, String email, String password, Boolean active) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.password = password;
        this.active = active;
        this.role = UserRole.STUDENT;
    }

    public User(RegisterRequest dto) {
        this.name = dto.name();
        this.email = dto.email();
        this.password = dto.password();
        this.active = true;
        this.role = UserRole.STUDENT;
    }
}