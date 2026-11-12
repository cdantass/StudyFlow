package com.studyflow.AI.service;

import com.studyflow.AI.dto.analytics.TopicPerformanceResponse;
import com.studyflow.AI.dto.studyprofile.StudyProfileResponse;
import com.studyflow.AI.entity.StudyProfile;
import com.studyflow.AI.entity.Subject;
import com.studyflow.AI.infra.exception.NotFoundException;
import com.studyflow.AI.repository.StudyProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class StudyProfileService {

    private final StudyProfileRepository repository;
    private final StudyAnalyticsService analyticsService;
    private final SubjectOwnershipService ownershipService;

    @Transactional
    public StudyProfileResponse generate(Long userId, Long subjectId) {

        Subject subject = ownershipService.validateOwner(subjectId);

        if (!subject.getUser().getId().equals(userId)) {
            throw new NotFoundException("User not found");
        }

        List<TopicPerformanceResponse> performance = analyticsService.analyze(subjectId);

        int totalQuestions = performance.stream()
                .mapToInt(TopicPerformanceResponse::totalQuestions)
                .sum();
        int totalCorrect = performance.stream()
                .mapToInt(TopicPerformanceResponse::correctAnswers)
                .sum();
        double accuracy = totalQuestions == 0 ? 0.0 : totalCorrect * 100.0 / totalQuestions;

        String weakest = performance.isEmpty() ? null : performance.getFirst().topic();
        String strongest = performance.isEmpty() ? null : performance.getLast().topic();

        StudyProfile profile = repository
                .findByUserIdAndSubjectId(userId, subjectId)
                .orElseGet(StudyProfile::new);

        profile.setUser(subject.getUser());
        profile.setSubject(subject);
        profile.setTotalQuestions(totalQuestions);
        profile.setTotalCorrectAnswers(totalCorrect);
        profile.setOverallAccuracy(accuracy);
        profile.setWeakestTopic(weakest);
        profile.setStrongestTopic(strongest);
        repository.save(profile);

        return new StudyProfileResponse(
                userId, totalQuestions, totalCorrect, accuracy, strongest, weakest
        );
    }
}