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
@RequiredArgsConstructor
@RequestMapping("/subjects/{subjectId}/materials")
public class StudyMaterialController {

    private final StudyMaterialService service;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public MaterialResponse register(
            @PathVariable Long subjectId,
            @RequestParam("file") MultipartFile file
    ) {

        return service.register(
                subjectId,
                file
        );
    }

    @GetMapping
    public List<MaterialResponse> findAll(
            @PathVariable Long subjectId
    ) {

        return service.findAll(subjectId);
    }

    @GetMapping("/{materialId}")
    public MaterialResponse findById(
            @PathVariable Long subjectId,
            @PathVariable Long materialId
    ) {

        return service.findById(
                subjectId,
                materialId
        );
    }

    @DeleteMapping("/{materialId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable Long subjectId,
            @PathVariable Long materialId
    ) {

        service.delete(
                subjectId,
                materialId
        );
    }
}