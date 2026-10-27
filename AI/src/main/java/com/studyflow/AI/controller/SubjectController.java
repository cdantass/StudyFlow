package com.studyflow.AI.controller;

import com.studyflow.AI.dto.subject.RegisterSubject;
import com.studyflow.AI.dto.subject.SubjectResponse;
import com.studyflow.AI.dto.subject.UpdateSubject;
import com.studyflow.AI.service.SubjectService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(
        name = "Subjects",
        description = "Operations related to study subjects"
)
@RestController
@RequestMapping("/users/{userId}/subjects")
@RequiredArgsConstructor
public class SubjectController {

    private final SubjectService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SubjectResponse register(
            @PathVariable Long userId,
            @RequestBody @Valid RegisterSubject dto
    ) {
        return service.register(userId, dto);
    }

    @GetMapping
    public List<SubjectResponse> findAll(
            @PathVariable Long userId
    ) {
        return service.findAll(userId);
    }

    @GetMapping("/{subjectId}")
    public SubjectResponse findById(
            @PathVariable Long userId,
            @PathVariable Long subjectId
    ) {
        return service.findById(userId, subjectId);
    }

    @PutMapping("/{subjectId}")
    public SubjectResponse update(
            @PathVariable Long userId,
            @PathVariable Long subjectId,
            @RequestBody @Valid UpdateSubject dto
    ) {
        return service.update(userId, subjectId, dto);
    }

    @DeleteMapping("/{subjectId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable Long userId,
            @PathVariable Long subjectId
    ) {
        service.delete(userId, subjectId);
    }
}