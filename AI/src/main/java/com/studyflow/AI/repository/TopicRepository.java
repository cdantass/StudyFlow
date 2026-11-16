package com.studyflow.AI.repository;

import com.studyflow.AI.entity.Topic;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface TopicRepository extends JpaRepository<Topic, Long> {

    List<Topic> findByActiveTrueOrderByNameAsc();

    List<Topic> findByIdInAndActiveTrue(Collection<Long> ids);

    List<Topic> findByDisciplineIdOrderByNameAsc(Long disciplineId);

    @Query("select t from Topic t join fetch t.discipline where t.id in :ids")
    List<Topic> findAllWithDisciplineByIdIn(@Param("ids") Collection<Long> ids);
}