package com.studyflow.AI.entity;

import com.studyflow.AI.dto.subject.RegisterSubject;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Getter
@Setter
@Table(name = "subjects")
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(of = "id")
public class Subject {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    private String title;

    public Subject(RegisterSubject dto, User user){
        this.user = this.user;
        this.title = dto.title();
    }
}
