package com.studyflow.AI.controller;

import com.studyflow.AI.dto.subject.RegisterSubject;
import com.studyflow.AI.dto.subject.SubjectResponse;
import com.studyflow.AI.dto.subject.UpdateSubject;
import com.studyflow.AI.service.SubjectService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/users/{userId}/subjects")
@RequiredArgsConstructor
public class SubjectController {

    private final SubjectService service;

    @PostMapping("/user/{userId}")
    @ResponseStatus(HttpStatus.CREATED)
    public SubjectResponse register(
            @PathVariable Long userId,
            @RequestBody @Valid RegisterSubject dto
    ) {
        return service.register(userId, dto);
    }

    @GetMapping("/{id}")
    public SubjectResponse findById(@PathVariable Long userId,
                                    @PathVariable Long subjectId) {
        return service.findById(userId, subjectId);
    }

    @GetMapping("/user/{userId}")
    public List<SubjectResponse> findAll(@PathVariable Long userId) {
        return service.findAll(userId);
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
    public void delete(@PathVariable Long userId,
                       @PathVariable Long subjectId) {
        service.delete(userId, subjectId);
    }
}