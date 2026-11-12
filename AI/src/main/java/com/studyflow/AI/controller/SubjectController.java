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
@RequiredArgsConstructor
@RequestMapping("/subjects")
public class SubjectController {

    private final SubjectService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SubjectResponse register(
            @Valid @RequestBody RegisterSubject dto
    ) {
        return service.register(dto);
    }

    @GetMapping
    public List<SubjectResponse> findAll() {
        return service.findAll();
    }

    @GetMapping("/{subjectId}")
    public SubjectResponse findById(
            @PathVariable Long subjectId
    ) {
        return service.findById(subjectId);
    }

    @PutMapping("/{subjectId}")
    public SubjectResponse update(
            @PathVariable Long subjectId,
            @Valid @RequestBody UpdateSubject dto
    ) {
        return service.update(subjectId, dto);
    }

    @DeleteMapping("/{subjectId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable Long subjectId
    ) {
        service.delete(subjectId);
    }
}
