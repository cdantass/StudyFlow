package com.studyflow.AI.controller;

import com.studyflow.AI.dto.StudyMaterials.MaterialResponse;
import com.studyflow.AI.service.StudyMaterialService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Tag(
        name = "Study Materials",
        description = "Manage uploaded study materials"
)
@RestController
@RequestMapping("/users/{userId}/subjects/{subjectId}/materials")
@RequiredArgsConstructor
public class StudyMaterialController {

    private final StudyMaterialService service;

    @PostMapping(
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    @ResponseStatus(HttpStatus.CREATED)
    public MaterialResponse register(
            @PathVariable Long userId,
            @PathVariable Long subjectId,
            @RequestParam("file") MultipartFile file
    ) {
        return service.register(
                userId,
                subjectId,
                file
        );
    }
    @GetMapping
    public List<MaterialResponse> findAll(
            @PathVariable Long userId,
            @PathVariable Long subjectId
    ) {
        return service.findAll(userId, subjectId);
    }

    @GetMapping("/{materialId}")
    public MaterialResponse findById(
            @PathVariable Long userId,
            @PathVariable Long subjectId,
            @PathVariable Long materialId
    ) {
        return service.findById(userId, subjectId, materialId);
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