package com.studyflow.AI.service;

import com.studyflow.AI.dto.analytics.TopicPerformanceResponse;
import com.studyflow.AI.dto.quiz.GenerateAdaptiveQuizRequest;
import com.studyflow.AI.entity.MaterialChunk;
import com.studyflow.AI.entity.Subject;
import com.studyflow.AI.entity.QuizQuestion;
import com.studyflow.AI.entity.QuizSession;
import com.studyflow.AI.infra.exception.NotFoundException;
import com.studyflow.AI.ia.OllamaService;
import com.studyflow.AI.repository.MaterialChunkRepository;
import com.studyflow.AI.repository.QuizQuestionRepository;
import com.studyflow.AI.repository.QuizSessionRepository;
import com.studyflow.AI.repository.SubjectRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdaptiveQuizService {

    private final StudyAnalyticsService analyticsService;

    private final SubjectRepository subjectRepository;

    private final MaterialChunkRepository chunkRepository;

    private final QuizSessionRepository sessionRepository;

    private final QuizQuestionRepository questionRepository;

    private final OllamaService ollamaService;

    private final ObjectMapper objectMapper;

    public Long generateAdaptiveQuiz(
            Long subjectId,
            GenerateAdaptiveQuizRequest request
    ) {

        Subject subject =
                subjectRepository.findById(subjectId)
                        .orElseThrow(
                                () -> new NotFoundException(
                                        "Subject not found"
                                )
                        );

        List<TopicPerformanceResponse> performance =
                analyticsService.analyze(subjectId);

        String weakTopics =
                performance.stream()
                        .limit(3)
                        .map(TopicPerformanceResponse::topic)
                        .collect(Collectors.joining(", "));

        String context =
                chunkRepository
                        .findAllBySubjectId(subjectId)
                        .stream()
                        .map(MaterialChunk::getContent)
                        .collect(Collectors.joining("\n\n"));

        String prompt = """
                O estudante possui dificuldade nos tópicos:

                %s

                Gere %d questões de nível %s.

                70%% das questões devem focar nesses tópicos.

                Retorne APENAS JSON:

                [
                  {
                    "topic":"...",
                    "question":"...",
                    "optionA":"...",
                    "optionB":"...",
                    "optionC":"...",
                    "optionD":"...",
                    "correctAnswer":"A"
                  }
                ]

                CONTEXTO:

                %s
                """
                .formatted(
                        weakTopics,
                        request.quantity(),
                        request.difficulty(),
                        context
                );

        try {

            String response =
                    ollamaService.generate(prompt);

            List<Map<String, String>> generated =
                    objectMapper.readValue(
                            response,
                            new TypeReference<>() {}
                    );

            QuizSession session =
                    new QuizSession();

            session.setSubject(subject);
            session.setDifficulty(
                    request.difficulty()
            );
            session.setTotalQuestions(
                    request.quantity()
            );
            session.setCreatedAt(
                    LocalDateTime.now()
            );

            session =
                    sessionRepository.save(
                            session
                    );

            QuizSession finalSession =
                    session;

            generated.forEach(item -> {

                QuizQuestion question =
                        new QuizQuestion();

                question.setSession(finalSession);

                question.setTopic(
                        item.get("topic")
                );

                question.setQuestion(
                        item.get("question")
                );

                question.setOptionA(
                        item.get("optionA")
                );

                question.setOptionB(
                        item.get("optionB")
                );

                question.setOptionC(
                        item.get("optionC")
                );

                question.setOptionD(
                        item.get("optionD")
                );

                question.setCorrectAnswer(
                        item.get("correctAnswer")
                );

                questionRepository.save(
                        question
                );
            });

            return session.getId();

        } catch (Exception exception) {

            throw new RuntimeException(
                    "Error generating adaptive quiz",
                    exception
            );
        }
    }
}