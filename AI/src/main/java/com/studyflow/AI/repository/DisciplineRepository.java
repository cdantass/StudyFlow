package com.studyflow.AI.repository;

import com.studyflow.AI.entity.Discipline;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DisciplineRepository extends JpaRepository<Discipline, Long> {

    List<Discipline> findByActiveTrueOrderByNameAsc();

    Optional<Discipline> findBySlug(String slug);
}