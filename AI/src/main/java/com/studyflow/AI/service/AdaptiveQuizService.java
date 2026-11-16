package com.studyflow.AI.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.studyflow.AI.dto.analytics.TopicPerformanceResponse;
import com.studyflow.AI.dto.quiz.GenerateAdaptiveQuizRequest;
import com.studyflow.AI.dto.quiz.QuizQuestionResponse;
import com.studyflow.AI.dto.quiz.QuizSessionResponse;
import com.studyflow.AI.entity.QuizQuestion;
import com.studyflow.AI.entity.QuizSession;
import com.studyflow.AI.entity.Subject;
import com.studyflow.AI.ia.AiJson;
import com.studyflow.AI.infra.exception.AiResponseException;
import com.studyflow.AI.infra.exception.NotFoundException;
import com.studyflow.AI.repository.QuizQuestionRepository;
import com.studyflow.AI.repository.QuizSessionRepository;
import io.micrometer.observation.annotation.Observed;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdaptiveQuizService {

    private static final int MAX_CONTEXT_CHARS = 12_000;
    private static final int DEFAULT_QUANTITY = 5;
    private static final int MAX_QUANTITY = 20;
    static final Set<String> VALID_ANSWERS = Set.of("A", "B", "C", "D", "E");

    private final StudyAnalyticsService analyticsService;
    private final GenerationContextService contextService;
    private final QuizSessionRepository sessionRepository;
    private final QuizQuestionRepository questionRepository;
    private final OllamaService ollamaService;
    private final SubjectOwnershipService ownershipService;
    private final TransactionTemplate transactionTemplate;

    @Observed(
            name = "studyflow.quiz.generate",
            contextualName = "adaptive-quiz"
    )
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

        String topic = GenerationContextService.cleanTopic(request.topic());

        // Com tema explícito o foco é o tema; os pontos fracos só entram no modo "geral".
        String weakTopics = topic != null ? "" : analyticsService
                .getWeaknesses(subjectId)
                .stream()
                .limit(3)
                .map(TopicPerformanceResponse::topic)
                .collect(Collectors.joining(", "));

        Optional<String> context =
                contextService.resolve(subject.getId(), topic, MAX_CONTEXT_CHARS);

        // Sem material e sem tema não há do que gerar.
        if (context.isEmpty() && topic == null) {
            throw new IllegalArgumentException(
                    "Subject has no materials; inform a topic to generate a quiz"
            );
        }

        String prompt = buildPrompt(quantity, difficulty, topic, weakTopics, context.orElse(null));

        List<Map<String, String>> generated = AiJson.parse(
                ollamaService.generate(prompt),
                new TypeReference<>() {}
        );

        String fallbackTopic = topic != null ? topic : "Geral";

        List<QuizQuestion> questions = generated.stream()
                .filter(Objects::nonNull)
                .map(item -> toQuestion(item, fallbackTopic))
                .filter(Objects::nonNull)
                .limit(quantity)
                .collect(Collectors.toList());

        if (questions.isEmpty()) {
            throw new AiResponseException("A IA não retornou questões válidas");
        }

        QuizSession session = saveQuiz(subject, difficulty, questions);

        List<QuizQuestionResponse> questionResponses = questions.stream()
                .sorted(Comparator.comparing(
                        QuizQuestion::getId,
                        Comparator.nullsLast(Long::compareTo)
                ))
                .map(QuizQuestionResponse::from)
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
                        .sorted(Comparator.comparing(QuizQuestion::getId))
                        .map(QuizQuestionResponse::from)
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

    private String buildPrompt(
            int quantity,
            String difficulty,
            String topic,
            String weakTopics,
            String context
    ) {
        String source;
        if (context != null && topic == null) {
            source = "Baseie as questões exclusivamente no CONTEXTO abaixo.";
        } else if (context != null) {
            source = "O tema é \"" + topic + "\". Use o CONTEXTO abaixo como base principal "
                    + "e complemente com conhecimento próprio apenas se faltar informação.";
        } else {
            source = "Não há material de apoio. Use seu conhecimento sobre o tema \""
                    + topic + "\", com precisão factual.";
        }

        String focus = weakTopics.isBlank()
                ? ""
                : "O estudante tem dificuldade nos tópicos: " + weakTopics
                + ". Cerca de 70 por cento das questões devem focar nesses tópicos.";

        return """
                Você é um elaborador de questões no estilo do ENEM.

                Gere %d questões de múltipla escolha, em português, de nível %s.
                %s
                %s

                Regras de cada questão:
                - Comece com um texto-base curto ou uma situação-problema contextualizada,
                  seguido de um enunciado claro. Tudo isso vai no campo "question".
                - Exatamente 5 alternativas (A, B, C, D, E), todas diferentes entre si,
                  com UMA única correta.
                - Os distratores devem ser plausíveis (erros conceituais ou de cálculo comuns).
                - Não use "todas as anteriores" nem "nenhuma das anteriores".
                - Varie a letra da alternativa correta entre as questões.
                - "topic" é o assunto específico da questão, em poucas palavras.

                Retorne APENAS JSON válido, sem texto antes ou depois:

                [
                  {
                    "topic":"...",
                    "question":"...",
                    "optionA":"...",
                    "optionB":"...",
                    "optionC":"...",
                    "optionD":"...",
                    "optionE":"...",
                    "correctAnswer":"A"
                  }
                ]
                %s
                """.formatted(
                quantity,
                difficulty,
                source,
                focus,
                context == null ? "" : "\nCONTEXTO:\n\n" + context + "\n"
        );
    }

    private QuizQuestion toQuestion(Map<String, String> item, String fallbackTopic) {
        String question = item.get("question");
        String[] options = {
                item.get("optionA"), item.get("optionB"), item.get("optionC"),
                item.get("optionD"), item.get("optionE")
        };
        String answer = item.get("correctAnswer");

        if (isBlank(question) || isBlank(answer)) {
            return null;
        }
        for (String option : options) {
            if (isBlank(option)) {
                return null;
            }
        }

        // Alternativas repetidas tornam a questão ambígua.
        Set<String> distinct = new HashSet<>();
        for (String option : options) {
            if (!distinct.add(option.trim().toLowerCase(Locale.ROOT))) {
                return null;
            }
        }

        String correct = answer.trim().toUpperCase(Locale.ROOT);

        if (!VALID_ANSWERS.contains(correct)) {
            return null;
        }

        QuizQuestion quizQuestion = new QuizQuestion();
        quizQuestion.setTopic(
                isBlank(item.get("topic")) ? fallbackTopic : item.get("topic").trim()
        );
        quizQuestion.setQuestion(question.trim());
        quizQuestion.setOptionA(options[0].trim());
        quizQuestion.setOptionB(options[1].trim());
        quizQuestion.setOptionC(options[2].trim());
        quizQuestion.setOptionD(options[3].trim());
        quizQuestion.setOptionE(options[4].trim());
        quizQuestion.setCorrectAnswer(correct);

        return quizQuestion;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    // Sessão + questões numa única transação, fora da chamada ao Ollama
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