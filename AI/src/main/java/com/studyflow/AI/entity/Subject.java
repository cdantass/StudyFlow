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

    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;

    private String title;

    public Subject(RegisterSubject dto){
        this.user = dto.user();
        this.title = dto.title();
    }
}
