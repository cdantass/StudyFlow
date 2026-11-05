package com.studyflow.AI.service;

import com.studyflow.AI.dto.analytics.TopicPerformanceResponse;
import com.studyflow.AI.dto.studyprofile.StudyProfileResponse;
import com.studyflow.AI.entity.StudyProfile;
import com.studyflow.AI.entity.User;
import com.studyflow.AI.infra.exception.NotFoundException;
import com.studyflow.AI.repository.StudyProfileRepository;
import com.studyflow.AI.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class StudyProfileService {

    private final StudyProfileRepository repository;

    private final UserRepository userRepository;

    private final StudyAnalyticsService analyticsService;

    public StudyProfileResponse generate(
            Long userId,
            Long subjectId
    ) {

        User user =
                userRepository.findById(userId)
                        .orElseThrow(
                                () -> new NotFoundException(
                                        "User not found"
                                )
                        );

        List<TopicPerformanceResponse> performance =
                analyticsService.analyze(
                        subjectId
                );

        int totalQuestions =
                performance.stream()
                        .mapToInt(
                                TopicPerformanceResponse
                                        ::totalQuestions
                        )
                        .sum();

        int totalCorrect =
                performance.stream()
                        .mapToInt(
                                TopicPerformanceResponse
                                        ::correctAnswers
                        )
                        .sum();

        double accuracy =
                totalQuestions == 0
                        ? 0
                        : totalCorrect * 100.0
                        / totalQuestions;

        String weakest =
                performance.getFirst()
                        .topic();

        String strongest =
                performance.getLast()
                        .topic();

        StudyProfile profile =
                repository.findByUserId(userId)
                        .orElseGet(
                                StudyProfile::new
                        );

        profile.setUser(user);
        profile.setTotalQuestions(totalQuestions);
        profile.setTotalCorrectAnswers(totalCorrect);
        profile.setOverallAccuracy(accuracy);
        profile.setWeakestTopic(weakest);
        profile.setStrongestTopic(strongest);

        repository.save(profile);

        return new StudyProfileResponse(
                userId,
                totalQuestions,
                totalCorrect,
                accuracy,
                strongest,
                weakest
        );
    }
}