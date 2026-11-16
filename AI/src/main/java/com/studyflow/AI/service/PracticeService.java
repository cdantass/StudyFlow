
package com.studyflow.AI.service;

import com.studyflow.AI.dto.practice.CreateAttemptRequest;
import com.studyflow.AI.dto.practice.DifficultyCounts;
import com.studyflow.AI.dto.practice.PracticeAvailabilityResponse;
import com.studyflow.AI.dto.practice.AttemptQuestionNavItem;
import com.studyflow.AI.dto.practice.AttemptStateResponse;

import com.studyflow.AI.entity.Attempt;
import com.studyflow.AI.entity.AttemptQuestion;
import com.studyflow.AI.entity.Question;
import com.studyflow.AI.entity.Topic;
import com.studyflow.AI.entity.User;

import com.studyflow.AI.entity.enums.AttemptStatus;
import com.studyflow.AI.entity.enums.DifficultyChoice;
import com.studyflow.AI.entity.enums.QuestionDifficulty;

import com.studyflow.AI.infra.exception.BusinessException;
import com.studyflow.AI.infra.exception.NotFoundException;

import com.studyflow.AI.mapper.AttemptMapper;

import com.studyflow.AI.repository.AttemptAnswerRepository;
import com.studyflow.AI.repository.AttemptQuestionRepository;
import com.studyflow.AI.repository.AttemptRepository;
import com.studyflow.AI.repository.FavoriteQuestionRepository;
import com.studyflow.AI.repository.QuestionRepository;
import com.studyflow.AI.repository.TopicRepository;

import com.studyflow.AI.repository.projection.AnswerHistoryRow;
import com.studyflow.AI.repository.projection.PoolRow;

import com.studyflow.AI.security.CurrentUserService;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PracticeService {

    private static final Set<Integer> ALLOWED_QUANTITIES =
            Set.of(5, 10, 15, 20);

    private final CurrentUserService currentUserService;

    private final TopicRepository topicRepository;

    private final QuestionRepository questionRepository;

    private final AttemptRepository attemptRepository;

    private final AttemptQuestionRepository attemptQuestionRepository;

    private final AttemptAnswerRepository attemptAnswerRepository;

    private final FavoriteQuestionRepository favoriteQuestionRepository;

    private final QuestionSelector questionSelector;

    /**
     * Verifica se existem questões suficientes
     * para a prática solicitada.
     *
     * Não cria tentativa e não altera a dificuldade escolhida.
     */
    @Transactional(readOnly = true)
    public PracticeAvailabilityResponse checkAvailability(
            CreateAttemptRequest request
    ) {

        validateRequest(request);

        User user = currentUserService.getCurrentUser();

        List<Topic> topics = findAndValidateTopics(request.topicIds());

        Set<Long> topicIds = topics.stream()
                .map(Topic::getId)
                .collect(Collectors.toSet());

        List<PoolRow> poolRows = findPool(request, topicIds);

        DifficultyCounts counts = countByDifficulty(poolRows);

        int availableForChoice = questionSelector.countAvailable(
                poolRows,
                topicIds,
                request.difficulty()
        );

        int availableMixed = counts.total();

        return new PracticeAvailabilityResponse(
                availableForChoice >= request.quantity(),
                request.quantity(),
                request.difficulty(),
                availableForChoice,
                counts,
                availableMixed >= request.quantity(),
                availableMixed
        );
    }

    /**
     * Cria uma tentativa e persiste suas questões.
     *
     * A operação é transacional:
     * se alguma etapa falhar, toda a criação será revertida.
     */
    @Transactional
    public AttemptStateResponse createAttempt(
            CreateAttemptRequest request
    ) {

        validateRequest(request);

        User user = currentUserService.getCurrentUser();

        List<Topic> topics = findAndValidateTopics(request.topicIds());

        attemptRepository.findFirstByUserIdAndStatusIn(
                user.getId(),
                EnumSet.of(AttemptStatus.IN_PROGRESS, AttemptStatus.PAUSED)
        ).ifPresent(active -> {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "ACTIVE_ATTEMPT_EXISTS",
                    "Finish or abandon the current attempt before starting a new one",
                    Map.of(
                            "attemptId", active.getId(),
                            "status", active.getStatus().name()
                    )
            );
        });

        Set<Long> topicIds = topics.stream()
                .map(Topic::getId)
                .collect(Collectors.toSet());

        List<PoolRow> poolRows = findPool(request, topicIds);

        DifficultyCounts counts = countByDifficulty(poolRows);

        int availableForChoice = questionSelector.countAvailable(
                poolRows,
                topicIds,
                request.difficulty()
        );

        if (availableForChoice < request.quantity()) {

            boolean canStartMixed = counts.total() >= request.quantity();

            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "INSUFFICIENT_QUESTIONS",
                    canStartMixed
                            ? "Not enough questions for the selected difficulty. MIXED is available."
                            : "Not enough approved questions for the selected topics.",
                    Map.of(
                            "requestedQuantity", request.quantity(),
                            "difficulty", request.difficulty().name(),
                            "availableForChoice", availableForChoice,
                            "availableMixed", counts.total(),
                            "canStartMixed", canStartMixed
                    )
            );
        }

        List<Long> questionIds = poolRows.stream()
                .map(PoolRow::getQuestionId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        List<AnswerHistoryRow> history = questionIds.isEmpty()
                ? List.of()
                : attemptAnswerRepository.findHistory(
                user.getId(),
                AttemptStatus.FINISHED,
                questionIds
        );

        Instant now = Instant.now();

        List<QuestionSelector.SelectedQuestion> selected =
                questionSelector.select(
                        poolRows,
                        history,
                        topicIds,
                        request.difficulty(),
                        request.quantity(),
                        now
                );

        Map<Long, Question> questionsById =
                loadSelectedQuestions(selected);

        Attempt attempt = createAttemptEntity(
                user,
                request,
                topics,
                now
        );

        attempt = attemptRepository.save(attempt);

        List<AttemptQuestion> attemptQuestions =
                createAttemptQuestions(
                        attempt,
                        selected,
                        questionsById
                );

        List<AttemptQuestion> savedQuestions =
                attemptQuestionRepository.saveAll(attemptQuestions);

        Set<Long> selectedIds = selected.stream()
                .map(QuestionSelector.SelectedQuestion::questionId)
                .collect(Collectors.toSet());

        Set<Long> favoriteIds = favoriteQuestionRepository
                .findFavoriteQuestionIds(user.getId(), selectedIds);

        List<AttemptQuestionNavItem> navigation =
                AttemptMapper.toNavItems(
                        savedQuestions,
                        Set.of(),
                        favoriteIds
                );

        return AttemptMapper.toState(
                attempt,
                navigation,
                now
        );
    }

    /**
     * Valida os dados recebidos.
     */
    private void validateRequest(CreateAttemptRequest request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Practice request is required"
            );
        }

        if (request.origin() == null
                || request.difficulty() == null
                || request.quantity() == null) {

            throw new IllegalArgumentException(
                    "Origin, difficulty and quantity are required"
            );
        }

        if (!ALLOWED_QUANTITIES.contains(request.quantity())) {
            throw new IllegalArgumentException(
                    "Quantity must be 5, 10, 15 or 20"
            );
        }

        if (request.topicIds() == null
                || request.topicIds().isEmpty()
                || request.topicIds().size() > 20) {

            throw new IllegalArgumentException(
                    "Select between 1 and 20 topics"
            );
        }

        if (request.topicIds().stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException(
                    "Topic ids cannot contain null values"
            );
        }

        if (new HashSet<>(request.topicIds()).size()
                != request.topicIds().size()) {

            throw new IllegalArgumentException(
                    "Duplicate topics are not allowed"
            );
        }
    }

    /**
     * Recupera somente assuntos ativos.
     */
    private List<Topic> findAndValidateTopics(
            List<Long> requestedTopicIds
    ) {

        List<Topic> topics =
                topicRepository.findByIdInAndActiveTrue(
                        requestedTopicIds
                );

        if (topics.size() != requestedTopicIds.size()) {
            throw new NotFoundException(
                    "One or more selected topics do not exist or are inactive"
            );
        }

        return topics;
    }

    /**
     * Busca questões aprovadas da origem e assuntos selecionados.
     */
    private List<PoolRow> findPool(
            CreateAttemptRequest request,
            Set<Long> topicIds
    ) {

        return questionRepository.findApprovedPoolRows(
                request.origin().name(),
                topicIds
        );
    }

    /**
     * Conta questões únicas por dificuldade.
     *
     * Uma questão relacionada a vários assuntos
     * é contabilizada apenas uma vez.
     */
    private DifficultyCounts countByDifficulty(
            List<PoolRow> poolRows
    ) {

        Map<Long, String> uniqueQuestions = new HashMap<>();

        for (PoolRow row : poolRows) {

            if (row == null
                    || row.getQuestionId() == null
                    || row.getDifficulty() == null) {
                continue;
            }

            uniqueQuestions.putIfAbsent(
                    row.getQuestionId(),
                    row.getDifficulty()
            );
        }

        int easy = 0;
        int medium = 0;
        int hard = 0;

        for (String difficulty : uniqueQuestions.values()) {

            switch (difficulty) {
                case "EASY" -> easy++;
                case "MEDIUM" -> medium++;
                case "HARD" -> hard++;
                default -> {
                }
            }
        }

        return DifficultyCounts.of(easy, medium, hard);
    }

    /**
     * Recupera as entidades completas das questões selecionadas.
     */
    private Map<Long, Question> loadSelectedQuestions(
            List<QuestionSelector.SelectedQuestion> selected
    ) {

        List<Long> ids = selected.stream()
                .map(QuestionSelector.SelectedQuestion::questionId)
                .toList();

        List<Question> questions =
                questionRepository.findAllById(ids);

        Map<Long, Question> questionsById = questions.stream()
                .collect(Collectors.toMap(
                        Question::getId,
                        Function.identity()
                ));

        if (questionsById.size() != ids.size()) {
            throw new NotFoundException(
                    "One or more selected questions are no longer available"
            );
        }

        return questionsById;
    }

    /**
     * Monta a entidade principal da tentativa.
     */
    private Attempt createAttemptEntity(
            User user,
            CreateAttemptRequest request,
            List<Topic> topics,
            Instant now
    ) {

        Attempt attempt = new Attempt();

        attempt.setUser(user);
        attempt.setOrigin(request.origin());
        attempt.setDifficultyChoice(request.difficulty());
        attempt.setRequestedQuantity(request.quantity());
        attempt.setStatus(AttemptStatus.IN_PROGRESS);
        attempt.setStartedAt(now);
        attempt.setCreatedAt(now);
        attempt.setTotalPausedSeconds(0L);
        attempt.setTopics(new HashSet<>(topics));

        return attempt;
    }

    /**
     * Monta as questões da tentativa com snapshots.
     */
    private List<AttemptQuestion> createAttemptQuestions(
            Attempt attempt,
            List<QuestionSelector.SelectedQuestion> selected,
            Map<Long, Question> questionsById
    ) {

        List<AttemptQuestion> result =
                new ArrayList<>(selected.size());

        int position = 1;

        for (QuestionSelector.SelectedQuestion selection : selected) {

            Question question =
                    questionsById.get(selection.questionId());

            if (question == null) {
                throw new NotFoundException(
                        "Selected question not found: "
                                + selection.questionId()
                );
            }

            AttemptQuestion attemptQuestion =
                    new AttemptQuestion();

            attemptQuestion.setAttempt(attempt);
            attemptQuestion.setQuestion(question);
            attemptQuestion.setPosition(position++);

            attemptQuestion.setDifficultySnapshot(
                    selection.difficulty()
            );

            attemptQuestion.setDisciplineIdSnapshot(
                    selection.disciplineId()
            );

            attemptQuestion.setTopicIdSnapshot(
                    selection.topicId()
            );

            result.add(attemptQuestion);
        }

        return result;
    }
}
