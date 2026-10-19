package com.studyflow.AI.entity;

import com.studyflow.AI.dto.users.RegisterRequest;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Getter
@Setter
@Table(name = "users")
@AllArgsConstructor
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

    public User(RegisterRequest dto){
        this.name = dto.name();
        this.email = dto.email();
        this.password = dto.password();
        this.active = true;
    }
}
