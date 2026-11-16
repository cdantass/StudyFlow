package com.studyflow.AI.service;

import com.studyflow.AI.dto.practice.AttemptQuestionResponse;
import com.studyflow.AI.dto.practice.AttemptResultResponse;
import com.studyflow.AI.dto.practice.AttemptStateResponse;
import com.studyflow.AI.dto.practice.SaveAnswerRequest;
import com.studyflow.AI.dto.practice.SaveAnswerResponse;

import com.studyflow.AI.entity.Attempt;
import com.studyflow.AI.entity.AttemptAnswer;
import com.studyflow.AI.entity.AttemptQuestion;
import com.studyflow.AI.entity.AttemptStat;
import com.studyflow.AI.entity.Discipline;
import com.studyflow.AI.entity.Question;
import com.studyflow.AI.entity.Topic;
import com.studyflow.AI.entity.User;

import com.studyflow.AI.entity.enums.AttemptStatus;
import com.studyflow.AI.entity.enums.QuestionDifficulty;
import com.studyflow.AI.entity.enums.StatDimension;

import com.studyflow.AI.infra.exception.BusinessException;
import com.studyflow.AI.infra.exception.NotFoundException;

import com.studyflow.AI.mapper.AttemptMapper;
import com.studyflow.AI.mapper.QuestionMapper;
import com.studyflow.AI.mapper.ResultMapper;

import com.studyflow.AI.repository.AttemptAnswerRepository;
import com.studyflow.AI.repository.AttemptQuestionRepository;
import com.studyflow.AI.repository.AttemptRepository;
import com.studyflow.AI.repository.AttemptStatRepository;
import com.studyflow.AI.repository.DisciplineRepository;
import com.studyflow.AI.repository.FavoriteQuestionRepository;
import com.studyflow.AI.repository.TopicRepository;

import com.studyflow.AI.security.CurrentUserService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Execução de uma tentativa de prática: consulta, navegação, respostas,
 * pausa/retomada, finalização e abandono.
 *
 * Regras gerais:
 * - toda consulta filtra pelo dono; tentativa de outro aluno é indistinguível de inexistente (404);
 * - operações que alteram a tentativa travam a linha (PESSIMISTIC_WRITE) para evitar corrida;
 * - o backend é a fonte de verdade do tempo (ver {@link AttemptTimeCalculator});
 * - nenhuma resposta durante a tentativa revela gabarito, resolução ou acerto/erro.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AttemptExecutionService {

    private static final Set<AttemptStatus> ACTIVE_STATUSES =
            Set.of(AttemptStatus.IN_PROGRESS, AttemptStatus.PAUSED);

    private final ErrorReviewService errorReviewService;

    private final CurrentUserService currentUserService;

    private final AttemptRepository attemptRepository;

    private final AttemptQuestionRepository attemptQuestionRepository;

    private final AttemptAnswerRepository attemptAnswerRepository;

    private final AttemptStatRepository attemptStatRepository;

    private final FavoriteQuestionRepository favoriteQuestionRepository;

    private final DisciplineRepository disciplineRepository;

    private final TopicRepository topicRepository;

    // ------------------------------------------------------------------
    // Consulta
    // ------------------------------------------------------------------

    /** Tentativa ativa (em andamento ou pausada) do aluno, se houver. */
    @Transactional(readOnly = true)
    public Optional<AttemptStateResponse> findActive() {

        User user = currentUserService.getCurrentUser();

        return attemptRepository
                .findFirstByUserIdAndStatusIn(user.getId(), ACTIVE_STATUSES)
                .map(attempt -> buildState(attempt, user.getId(), Instant.now()));
    }

    /** Estado da tentativa em qualquer status (o frontend precisa dele para a tela de pausa). */
    @Transactional(readOnly = true)
    public AttemptStateResponse getState(Long attemptId) {

        User user = currentUserService.getCurrentUser();

        Attempt attempt = loadOwned(attemptId, user.getId());

        return buildState(attempt, user.getId(), Instant.now());
    }

    /** Carrega uma questão da tentativa. Só funciona com a tentativa em andamento. */
    @Transactional(readOnly = true)
    public AttemptQuestionResponse getQuestion(Long attemptId, int position) {

        User user = currentUserService.getCurrentUser();

        Attempt attempt = loadOwned(attemptId, user.getId());

        requireInProgress(attempt);

        AttemptQuestion attemptQuestion = loadQuestion(attemptId, position);

        String selectedLabel = attemptAnswerRepository
                .findByAttemptQuestionId(attemptQuestion.getId())
                .map(AttemptAnswer::getSelectedLabel)
                .orElse(null);

        boolean favorite = favoriteQuestionRepository.existsByUserIdAndQuestionId(
                user.getId(),
                attemptQuestion.getQuestion().getId()
        );

        return QuestionMapper.toAttemptQuestion(
                attemptQuestion,
                attempt.getRequestedQuantity(),
                selectedLabel,
                favorite
        );
    }

    // ------------------------------------------------------------------
    // Respostas
    // ------------------------------------------------------------------

    /**
     * Salva (ou altera) a resposta de uma questão.
     *
     * O tempo informado pelo cliente é só um delta: o backend o limita ao tempo
     * efetivo da tentativa que ainda não foi atribuído a nenhuma questão.
     */
    @Transactional
    public SaveAnswerResponse saveAnswer(Long attemptId, int position, SaveAnswerRequest request) {

        User user = currentUserService.getCurrentUser();

        Attempt attempt = loadOwnedForUpdate(attemptId, user.getId());

        requireInProgress(attempt);

        AttemptQuestion attemptQuestion = loadQuestion(attemptId, position);

        String label = request.selectedLabel().trim().toUpperCase(Locale.ROOT);

        boolean validAlternative = attemptQuestion.getQuestion().getAlternatives().stream()
                .anyMatch(alternative -> alternative.getLabel().equalsIgnoreCase(label));

        if (!validAlternative) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_ALTERNATIVE",
                    "The selected alternative does not exist in this question",
                    Map.of("position", position, "selectedLabel", label)
            );
        }

        Instant now = Instant.now();

        List<AttemptAnswer> answers = attemptAnswerRepository.findByAttemptQuestionAttemptId(attemptId);

        AttemptAnswer existing = answers.stream()
                .filter(item -> item.getAttemptQuestion().getId().equals(attemptQuestion.getId()))
                .findFirst()
                .orElse(null);

        boolean created = existing == null;

        int spentOnOtherQuestions = answers.stream()
                .filter(item -> item != existing)
                .mapToInt(AttemptAnswer::getTimeSpentSeconds)
                .sum();

        int spentOnThisQuestion = created ? 0 : existing.getTimeSpentSeconds();

        long budget = Math.max(
                0L,
                AttemptTimeCalculator.elapsedSeconds(attempt, now)
                        - spentOnOtherQuestions
                        - spentOnThisQuestion
        );

        int requestedDelta = request.timeSpentDeltaSeconds() == null
                ? 0
                : request.timeSpentDeltaSeconds();

        int appliedDelta = (int) Math.min(requestedDelta, budget);

        AttemptAnswer answer;

        if (created) {

            answer = new AttemptAnswer();
            answer.setAttemptQuestion(attemptQuestion);
            answer.setSelectedLabel(label);
            answer.setAnsweredAt(now);
            answer.setChangeCount(0);
            answer.setTimeSpentSeconds(appliedDelta);

        } else {

            answer = existing;

            if (!answer.getSelectedLabel().equals(label)) {
                answer.setSelectedLabel(label);
                answer.setAnsweredAt(now);
                answer.setChangeCount(answer.getChangeCount() + 1);
            }

            answer.setTimeSpentSeconds(spentOnThisQuestion + appliedDelta);
        }

        attemptAnswerRepository.save(answer);

        return new SaveAnswerResponse(
                position,
                label,
                answers.size() + (created ? 1 : 0),
                attempt.getRequestedQuantity()
        );
    }

    // ------------------------------------------------------------------
    // Pausar / retomar
    // ------------------------------------------------------------------

    /** Pausa a tentativa. Idempotente: pausar uma tentativa já pausada devolve o estado atual. */
    @Transactional
    public AttemptStateResponse pause(Long attemptId) {

        User user = currentUserService.getCurrentUser();

        Attempt attempt = loadOwnedForUpdate(attemptId, user.getId());

        Instant now = Instant.now();

        switch (attempt.getStatus()) {

            case PAUSED -> {
                // já está pausada: nada a fazer
            }

            case IN_PROGRESS -> {
                attempt.setStatus(AttemptStatus.PAUSED);
                attempt.setPausedAt(now);
                attemptRepository.save(attempt);
            }

            default -> throw notActive(attempt);
        }

        return buildState(attempt, user.getId(), now);
    }

    /** Retoma a tentativa. Idempotente: retomar uma tentativa em andamento devolve o estado atual. */
    @Transactional
    public AttemptStateResponse resume(Long attemptId) {

        User user = currentUserService.getCurrentUser();

        Attempt attempt = loadOwnedForUpdate(attemptId, user.getId());

        Instant now = Instant.now();

        switch (attempt.getStatus()) {

            case IN_PROGRESS -> {
                // já está em andamento: nada a fazer
            }

            case PAUSED -> {
                closePause(attempt, now);
                attempt.setStatus(AttemptStatus.IN_PROGRESS);
                attempt.setResumedAt(now);
                attemptRepository.save(attempt);
            }

            default -> throw notActive(attempt);
        }

        return buildState(attempt, user.getId(), now);
    }

    // ------------------------------------------------------------------
    // Finalizar / abandonar
    // ------------------------------------------------------------------

    /**
     * Finaliza a tentativa: exige todas as questões respondidas, corrige,
     * grava as estatísticas e congela o tempo efetivo.
     *
     * Idempotente: finalizar uma tentativa já finalizada devolve o mesmo resultado.
     */
    @Transactional
    public AttemptResultResponse finish(Long attemptId) {

        User user = currentUserService.getCurrentUser();

        Attempt attempt = loadOwnedForUpdate(attemptId, user.getId());

        if (attempt.getStatus() == AttemptStatus.FINISHED) {
            return buildResult(attempt, attemptStatRepository.findByAttemptId(attemptId));
        }

        if (attempt.getStatus() == AttemptStatus.ABANDONED) {
            throw notActive(attempt);
        }

        List<AttemptQuestion> questions =
                attemptQuestionRepository.findWithQuestionByAttemptId(attemptId);

        Map<Long, AttemptAnswer> answersByQuestion = attemptAnswerRepository
                .findByAttemptQuestionAttemptId(attemptId)
                .stream()
                .collect(Collectors.toMap(
                        answer -> answer.getAttemptQuestion().getId(),
                        Function.identity()
                ));

        List<Integer> pendingPositions = questions.stream()
                .filter(question -> !answersByQuestion.containsKey(question.getId()))
                .map(AttemptQuestion::getPosition)
                .toList();

        if (!pendingPositions.isEmpty()) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "PENDING_ANSWERS",
                    "Answer all questions before finishing the attempt",
                    Map.of(
                            "pendingCount", pendingPositions.size(),
                            "pendingPositions", pendingPositions
                    )
            );
        }

        int correctCount = grade(questions, answersByQuestion);

        Instant now = Instant.now();

        if (attempt.getStatus() == AttemptStatus.PAUSED) {
            closePause(attempt, now);
        }

        attempt.setStatus(AttemptStatus.FINISHED);
        attempt.setFinishedAt(now);
        attempt.setEffectiveSeconds(AttemptTimeCalculator.elapsedSeconds(attempt, now));
        attempt.setCorrectCount(correctCount);
        attempt.setTotalCount(questions.size());

        attemptRepository.save(attempt);

        List<AttemptStat> stats = buildStats(attempt, questions, answersByQuestion);

        attemptStatRepository.saveAll(stats);

        List<Question> wrongQuestions = questions.stream()
                .filter(item -> item.getQuestion().getCorrectLabel() != null)
                .filter(item -> Boolean.FALSE.equals(answersByQuestion.get(item.getId()).getCorrect()))
                .map(AttemptQuestion::getQuestion)
                .toList();

        errorReviewService.recordWrongAnswers(user, attempt.getId(), wrongQuestions, now);

        return buildResult(attempt, stats);
    }

    /**
     * Abandona a tentativa ativa, liberando o aluno para iniciar outra
     * (existe no máximo uma tentativa ativa por aluno).
     * Tentativas abandonadas não entram em histórico nem em estatísticas.
     */
    @Transactional
    public AttemptStateResponse abandon(Long attemptId) {

        User user = currentUserService.getCurrentUser();

        Attempt attempt = loadOwnedForUpdate(attemptId, user.getId());

        Instant now = Instant.now();

        switch (attempt.getStatus()) {

            case ABANDONED -> {
                // já abandonada: nada a fazer
            }

            case IN_PROGRESS, PAUSED -> {

                if (attempt.getStatus() == AttemptStatus.PAUSED) {
                    closePause(attempt, now);
                }

                attempt.setStatus(AttemptStatus.ABANDONED);
                attempt.setFinishedAt(now);
                attemptRepository.save(attempt);
            }

            default -> throw notActive(attempt);
        }

        return buildState(attempt, user.getId(), now);
    }

    // ------------------------------------------------------------------
    // Internos
    // ------------------------------------------------------------------

    private Attempt loadOwned(Long attemptId, Long userId) {

        return attemptRepository.findByIdAndUserId(attemptId, userId)
                .orElseThrow(() -> new NotFoundException("Attempt not found"));
    }

    private Attempt loadOwnedForUpdate(Long attemptId, Long userId) {

        return attemptRepository.findByIdAndUserIdForUpdate(attemptId, userId)
                .orElseThrow(() -> new NotFoundException("Attempt not found"));
    }

    private AttemptQuestion loadQuestion(Long attemptId, int position) {

        return attemptQuestionRepository
                .findWithQuestionByAttemptIdAndPosition(attemptId, position)
                .orElseThrow(() -> new NotFoundException("Question not found in this attempt"));
    }

    private void requireInProgress(Attempt attempt) {

        if (attempt.getStatus() == AttemptStatus.IN_PROGRESS) {
            return;
        }

        if (attempt.getStatus() == AttemptStatus.PAUSED) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "ATTEMPT_PAUSED",
                    "Resume the attempt to continue",
                    Map.of("attemptId", attempt.getId())
            );
        }

        throw notActive(attempt);
    }

    private BusinessException notActive(Attempt attempt) {

        return new BusinessException(
                HttpStatus.CONFLICT,
                "ATTEMPT_NOT_ACTIVE",
                "This attempt is no longer active",
                Map.of(
                        "attemptId", attempt.getId(),
                        "status", attempt.getStatus().name()
                )
        );
    }

    /** Soma o período de pausa corrente ao total e limpa pausedAt. */
    private void closePause(Attempt attempt, Instant now) {

        long current = attempt.getPausedAt() == null
                ? 0L
                : Math.max(0L, Duration.between(attempt.getPausedAt(), now).getSeconds());

        long previous = attempt.getTotalPausedSeconds() == null
                ? 0L
                : attempt.getTotalPausedSeconds();

        attempt.setTotalPausedSeconds(previous + current);
        attempt.setPausedAt(null);
    }

    private AttemptStateResponse buildState(Attempt attempt, Long userId, Instant now) {

        List<AttemptQuestion> questions =
                attemptQuestionRepository.findWithQuestionByAttemptId(attempt.getId());

        Set<Integer> answeredPositions =
                new HashSet<>(attemptAnswerRepository.findAnsweredPositions(attempt.getId()));

        Set<Long> questionIds = questions.stream()
                .map(question -> question.getQuestion().getId())
                .collect(Collectors.toSet());

        Set<Long> favoriteIds = questionIds.isEmpty()
                ? Set.of()
                : favoriteQuestionRepository.findFavoriteQuestionIds(userId, questionIds);

        return AttemptMapper.toState(
                attempt,
                AttemptMapper.toNavItems(questions, answeredPositions, favoriteIds),
                now
        );
    }

    /** Marca cada resposta como certa/errada com o gabarito atual e devolve o total de acertos. */
    private int grade(List<AttemptQuestion> questions, Map<Long, AttemptAnswer> answersByQuestion) {

        int correctCount = 0;

        List<AttemptAnswer> graded = new ArrayList<>(questions.size());

        for (AttemptQuestion attemptQuestion : questions) {

            AttemptAnswer answer = answersByQuestion.get(attemptQuestion.getId());

            Question question = attemptQuestion.getQuestion();

            if (question.getCorrectLabel() == null) {
                log.warn("Question {} has no answer key; counting the answer as incorrect", question.getId());
            }

            boolean correct = question.getCorrectLabel() != null
                    && question.getCorrectLabel().equalsIgnoreCase(answer.getSelectedLabel());

            answer.setCorrect(correct);

            graded.add(answer);

            if (correct) {
                correctCount++;
            }
        }

        attemptAnswerRepository.saveAll(graded);

        return correctCount;
    }

    /**
     * Estatísticas por dificuldade, disciplina e assunto, calculadas a partir dos
     * snapshots tirados no sorteio (reclassificar a questão depois não as altera).
     */
    private List<AttemptStat> buildStats(
            Attempt attempt,
            List<AttemptQuestion> questions,
            Map<Long, AttemptAnswer> answersByQuestion
    ) {

        Map<QuestionDifficulty, int[]> byDifficulty = new EnumMap<>(QuestionDifficulty.class);
        Map<Long, int[]> byDiscipline = new LinkedHashMap<>();
        Map<Long, int[]> byTopic = new LinkedHashMap<>();

        for (AttemptQuestion attemptQuestion : questions) {

            boolean correct = Boolean.TRUE.equals(
                    answersByQuestion.get(attemptQuestion.getId()).getCorrect()
            );

            tally(byDifficulty.computeIfAbsent(attemptQuestion.getDifficultySnapshot(), key -> new int[2]), correct);

            if (attemptQuestion.getDisciplineIdSnapshot() != null) {
                tally(byDiscipline.computeIfAbsent(attemptQuestion.getDisciplineIdSnapshot(), key -> new int[2]), correct);
            }

            if (attemptQuestion.getTopicIdSnapshot() != null) {
                tally(byTopic.computeIfAbsent(attemptQuestion.getTopicIdSnapshot(), key -> new int[2]), correct);
            }
        }

        List<AttemptStat> stats = new ArrayList<>();

        byDifficulty.forEach((difficulty, counts) -> {
            AttemptStat stat = newStat(attempt, StatDimension.DIFFICULTY, counts);
            stat.setDifficulty(difficulty);
            stats.add(stat);
        });

        byDiscipline.forEach((id, counts) -> {
            AttemptStat stat = newStat(attempt, StatDimension.DISCIPLINE, counts);
            stat.setRefId(id);
            stats.add(stat);
        });

        byTopic.forEach((id, counts) -> {
            AttemptStat stat = newStat(attempt, StatDimension.TOPIC, counts);
            stat.setRefId(id);
            stats.add(stat);
        });

        return stats;
    }

    /** counts[0] = total, counts[1] = acertos. */
    private void tally(int[] counts, boolean correct) {

        counts[0]++;

        if (correct) {
            counts[1]++;
        }
    }

    private AttemptStat newStat(Attempt attempt, StatDimension dimension, int[] counts) {

        AttemptStat stat = new AttemptStat();

        stat.setAttempt(attempt);
        stat.setDimension(dimension);
        stat.setTotal(counts[0]);
        stat.setCorrect(counts[1]);

        return stat;
    }

    private AttemptResultResponse buildResult(Attempt attempt, List<AttemptStat> stats) {

        Set<Long> disciplineIds = refIds(stats, StatDimension.DISCIPLINE);
        Set<Long> topicIds = refIds(stats, StatDimension.TOPIC);

        Map<Long, String> disciplineNames = disciplineIds.isEmpty()
                ? Map.of()
                : disciplineRepository.findAllById(disciplineIds).stream()
                .collect(Collectors.toMap(Discipline::getId, Discipline::getName));

        Map<Long, String> topicNames = topicIds.isEmpty()
                ? Map.of()
                : topicRepository.findAllById(topicIds).stream()
                .collect(Collectors.toMap(Topic::getId, Topic::getName));

        return ResultMapper.toResult(attempt, stats, disciplineNames, topicNames);
    }

    private Set<Long> refIds(List<AttemptStat> stats, StatDimension dimension) {

        return stats.stream()
                .filter(stat -> stat.getDimension() == dimension)
                .map(AttemptStat::getRefId)
                .collect(Collectors.toSet());
    }
}
