package com.studyflow.AI.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.studyflow.AI.dto.analytics.TopicPerformanceResponse;
import com.studyflow.AI.dto.quiz.GenerateAdaptiveQuizRequest;
import com.studyflow.AI.dto.quiz.QuizQuestionResponse;
import com.studyflow.AI.dto.quiz.QuizSessionResponse;
import com.studyflow.AI.entity.MaterialChunk;
import com.studyflow.AI.entity.QuizQuestion;
import com.studyflow.AI.entity.QuizSession;
import com.studyflow.AI.entity.Subject;
import com.studyflow.AI.ia.AiJson;
import com.studyflow.AI.ia.ContextLimiter;
import com.studyflow.AI.ia.OllamaService;
import com.studyflow.AI.infra.exception.AiResponseException;
import com.studyflow.AI.infra.exception.NotFoundException;
import com.studyflow.AI.repository.MaterialChunkRepository;
import com.studyflow.AI.repository.QuizQuestionRepository;
import com.studyflow.AI.repository.QuizSessionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdaptiveQuizService {

    private static final int MAX_CONTEXT_CHARS = 12_000;
    private static final int DEFAULT_QUANTITY = 5;
    private static final int MAX_QUANTITY = 20;
    private static final Set<String> VALID_ANSWERS = Set.of("A", "B", "C", "D");

    private final StudyAnalyticsService analyticsService;
    private final MaterialChunkRepository chunkRepository;
    private final QuizSessionRepository sessionRepository;
    private final QuizQuestionRepository questionRepository;
    private final OllamaService ollamaService;
    private final SubjectOwnershipService ownershipService;
    private final TransactionTemplate transactionTemplate;

    public QuizSessionResponse generateAdaptiveQuiz(
            Long subjectId,
            GenerateAdaptiveQuizRequest request
    ) {
        Subject subject = ownershipService.validateOwner(subjectId);

        int quantity = request.quantity() == null
                ? DEFAULT_QUANTITY
                : Math.max(1, Math.min(request.quantity(), MAX_QUANTITY));

        String difficulty = request.difficulty() == null
                || request.difficulty().isBlank()
                ? "MEDIUM"
                : request.difficulty().trim().toUpperCase();

        String weakTopics =
                analyticsService
                        .getWeaknesses(subjectId)
                        .stream()
                        .limit(3)
                        .map(TopicPerformanceResponse::topic)
                        .collect(Collectors.joining(", "));

        List<String> chunks =
                chunkRepository.findAllBySubjectId(subject.getId())
                        .stream()
                        .map(MaterialChunk::getContent)
                        .toList();

        if (chunks.isEmpty()) {
            throw new IllegalArgumentException(
                    "Subject has no materials to generate a quiz from"
            );
        }

        String focus = weakTopics.isBlank()
                ? "O estudante ainda não tem histórico de erros; distribua as questões pelo conteúdo."
                : "O estudante tem dificuldade nos tópicos: " + weakTopics
                + ". Cerca de 70 por cento das questões devem focar nesses tópicos.";

        String prompt = """
                %s

                Gere %d questões de múltipla escolha, em português, de nível %s,
                baseadas exclusivamente no contexto abaixo.

                Retorne APENAS JSON válido, sem texto antes ou depois:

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
                """.formatted(
                focus,
                quantity,
                difficulty,
                ContextLimiter.join(chunks, MAX_CONTEXT_CHARS)
        );

        List<Map<String, String>> generated = AiJson.parse(
                ollamaService.generate(prompt),
                new TypeReference<>() {}
        );

        List<QuizQuestion> questions = generated.stream()
                .filter(Objects::nonNull)
                .map(this::toQuestion)
                .filter(Objects::nonNull)
                .limit(quantity)
                .collect(Collectors.toList());

        if (questions.isEmpty()) {
            throw new AiResponseException("A IA não retornou questões válidas");
        }

        QuizSession session = saveQuiz(subject, difficulty, questions);

        List<QuizQuestionResponse> questionResponses = questions.stream()
                .sorted(java.util.Comparator.comparing(
                        QuizQuestion::getId,
                        java.util.Comparator.nullsLast(Long::compareTo)
                ))
                .map(question -> new QuizQuestionResponse(
                        question.getId(),
                        question.getQuestion(),
                        question.getOptionA(),
                        question.getOptionB(),
                        question.getOptionC(),
                        question.getOptionD()
                ))
                .toList();

        return new QuizSessionResponse(
                session.getId(),
                questions.size(),
                difficulty,
                questionResponses
        );
    }

    public QuizSessionResponse getSession(Long sessionId) {
        QuizSession session =
                sessionRepository.findById(sessionId)
                        .orElseThrow(() -> new NotFoundException("Quiz session not found"));

        ownershipService.validateOwner(session.getSubject().getId());

        List<QuizQuestionResponse> questions =
                questionRepository.findAllBySessionId(sessionId)
                        .stream()
                        .sorted(java.util.Comparator.comparing(QuizQuestion::getId))
                        .map(question -> new QuizQuestionResponse(
                                question.getId(),
                                question.getQuestion(),
                                question.getOptionA(),
                                question.getOptionB(),
                                question.getOptionC(),
                                question.getOptionD()
                        ))
                        .toList();

        int total = session.getTotalQuestions() == null
                ? questions.size()
                : session.getTotalQuestions();

        return new QuizSessionResponse(
                session.getId(),
                total,
                session.getDifficulty(),
                questions
        );
    }

    private QuizQuestion toQuestion(Map<String, String> item) {
        String question = item.get("question");
        String a = item.get("optionA");
        String b = item.get("optionB");
        String c = item.get("optionC");
        String d = item.get("optionD");
        String answer = item.get("correctAnswer");

        if (isBlank(question) || isBlank(a) || isBlank(b)
                || isBlank(c) || isBlank(d) || isBlank(answer)) {
            return null;
        }

        String correct = answer.trim().toUpperCase(java.util.Locale.ROOT);

        if (!VALID_ANSWERS.contains(correct)) {
            return null;
        }

        QuizQuestion quizQuestion = new QuizQuestion();
        quizQuestion.setTopic(
                isBlank(item.get("topic")) ? "Geral" : item.get("topic").trim()
        );
        quizQuestion.setQuestion(question.trim());
        quizQuestion.setOptionA(a.trim());
        quizQuestion.setOptionB(b.trim());
        quizQuestion.setOptionC(c.trim());
        quizQuestion.setOptionD(d.trim());
        quizQuestion.setCorrectAnswer(correct);

        return quizQuestion;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    // Sessão + questões numa única transação. Antes havia @Transactional num método protected
    // chamado internamente (sem efeito). Fica fora da chamada ao Ollama de propósito,
    // para não segurar conexão do banco por minutos.
    private QuizSession saveQuiz(
            Subject subject,
            String difficulty,
            List<QuizQuestion> questions
    ) {
        return transactionTemplate.execute(status ->
                persistQuiz(subject, difficulty, questions));
    }

    private QuizSession persistQuiz(
            Subject subject,
            String difficulty,
            List<QuizQuestion> questions
    ) {

        QuizSession session = new QuizSession();

        session.setSubject(subject);
        session.setDifficulty(difficulty);
        session.setTotalQuestions(questions.size());
        session.setCreatedAt(LocalDateTime.now());

        sessionRepository.save(session);

        questions.forEach(question -> question.setSession(session));

        questionRepository.saveAll(questions);

        return session;
    }
}