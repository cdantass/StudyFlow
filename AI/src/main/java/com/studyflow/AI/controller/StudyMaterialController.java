package com.studyflow.AI.controller;

import com.studyflow.AI.dto.StudyMaterials.MaterialResponse;
import com.studyflow.AI.dto.StudyMaterials.RegisterMaterial;
import com.studyflow.AI.service.StudyMaterialService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/users/{userId}/subjects/{subjectId}/materials")
@RequiredArgsConstructor
public class StudyMaterialController {

    private final StudyMaterialService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MaterialResponse register(
            @PathVariable Long userId,
            @PathVariable Long subjectId,
            @RequestBody @Valid RegisterMaterial dto
    ) {
        return service.register(userId, subjectId, dto);
    }

    @GetMapping("/{materialId}")
    public MaterialResponse findById(
            @PathVariable Long userId,
            @PathVariable Long subjectId,
            @PathVariable Long materialId
    ) {
        return service.findById(userId, subjectId, materialId);
    }

    @GetMapping
    public List<MaterialResponse> findAll(
            @PathVariable Long userId,
            @PathVariable Long subjectId
    ) {
        return service.findAll(userId, subjectId);
    }

    @DeleteMapping("/{materialId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable Long userId,
            @PathVariable Long subjectId,
            @PathVariable Long materialId
    ) {
        service.delete(userId, subjectId, materialId);
    }
}