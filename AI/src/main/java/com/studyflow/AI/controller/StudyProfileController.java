package com.studyflow.AI.controller;

import com.studyflow.AI.dto.studyprofile.StudyProfileResponse;
import com.studyflow.AI.service.StudyProfileService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/users/{userId}/study-profile")
public class StudyProfileController {

    private final StudyProfileService service;

    @GetMapping("/{subjectId}")
    public StudyProfileResponse getProfile(
            @PathVariable Long userId,
            @PathVariable Long subjectId
    ) {

        return service.generate(
                userId,
                subjectId
        );
    }
}
