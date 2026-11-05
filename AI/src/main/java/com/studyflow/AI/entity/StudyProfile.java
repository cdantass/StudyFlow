package com.studyflow.AI.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "study_profiles")
public class StudyProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    private User user;

    private Integer totalQuestions;

    private Integer totalCorrectAnswers;

    private Double overallAccuracy;

    private String strongestTopic;

    private String weakestTopic;
}