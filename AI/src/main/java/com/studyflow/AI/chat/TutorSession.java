package com.studyflow.AI.chat;

import com.studyflow.AI.entity.Subject;
import com.studyflow.AI.entity.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
@Table(name = "tutor_sessions")
public class TutorSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    private User user;

    @ManyToOne
    private Subject subject;

    @Enumerated(EnumType.STRING)
    private SessionMode mode;

    private String state;

    private String difficulty;

    private Integer quantity;
}