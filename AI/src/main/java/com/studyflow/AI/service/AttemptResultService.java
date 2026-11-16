package com.studyflow.AI.service;

import com.studyflow.AI.dto.common.PageResponse;
import com.studyflow.AI.dto.practice.AttemptResultResponse;
import com.studyflow.AI.dto.practice.AttemptSummaryResponse;

import com.studyflow.AI.entity.Attempt;
import com.studyflow.AI.entity.AttemptStat;
import com.studyflow.AI.entity.Discipline;
import com.studyflow.AI.entity.Topic;
import com.studyflow.AI.entity.User;

import com.studyflow.AI.entity.enums.AttemptStatus;
import com.studyflow.AI.entity.enums.StatDimension;

import com.studyflow.AI.infra.exception.BusinessException;
import com.studyflow.AI.infra.exception.NotFoundException;

import com.studyflow.AI.mapper.ResultMapper;

import com.studyflow.AI.repository.AttemptRepository;
import com.studyflow.AI.repository.AttemptStatRepository;
import com.studyflow.AI.repository.DisciplineRepository;
import com.studyflow.AI.repository.TopicRepository;

import com.studyflow.AI.security.CurrentUserService;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/** Consulta de resultado e histórico. Só enxerga tentativas FINISHED do próprio aluno. */
@Service
@RequiredArgsConstructor
public class AttemptResultService {

    private static final int MAX_PAGE_SIZE = 50;

    private final CurrentUserService currentUserService;

    private final AttemptRepository attemptRepository;

    private final AttemptStatRepository attemptStatRepository;

    private final DisciplineRepository disciplineRepository;

    private final TopicRepository topicRepository;

    @Transactional(readOnly = true)
    public AttemptResultResponse getResult(Long attemptId) {

        User user = currentUserService.getCurrentUser();

        Attempt attempt = attemptRepository.findByIdAndUserId(attemptId, user.getId())
                .orElseThrow(() -> new NotFoundException("Attempt not found"));

        if (attempt.getStatus() != AttemptStatus.FINISHED) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "ATTEMPT_NOT_FINISHED",
                    "Result is only available for finished attempts",
                    Map.of(
                            "attemptId", attempt.getId(),
                            "status", attempt.getStatus().name()
                    )
            );
        }

        List<AttemptStat> stats = attemptStatRepository.findByAttemptId(attemptId);

        return ResultMapper.toResult(
                attempt,
                stats,
                disciplineNames(refIds(stats, StatDimension.DISCIPLINE)),
                topicNames(refIds(stats, StatDimension.TOPIC))
        );
    }

    /** Histórico de tentativas finalizadas, da mais recente para a mais antiga. */
    @Transactional(readOnly = true)
    public PageResponse<AttemptSummaryResponse> history(int page, int size) {

        if (page < 0) {
            throw new IllegalArgumentException("Page must be zero or greater");
        }

        int pageSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);

        User user = currentUserService.getCurrentUser();

        Page<Attempt> attempts = attemptRepository.findByUserIdAndStatusOrderByFinishedAtDesc(
                user.getId(),
                AttemptStatus.FINISHED,
                PageRequest.of(page, pageSize)
        );

        List<Long> attemptIds = attempts.getContent().stream()
                .map(Attempt::getId)
                .toList();

        List<AttemptStat> allStats = attemptIds.isEmpty()
                ? List.of()
                : attemptStatRepository.findByAttemptIdIn(attemptIds);

        Map<Long, List<AttemptStat>> statsByAttempt = allStats.stream()
                .collect(Collectors.groupingBy(stat -> stat.getAttempt().getId()));

        Map<Long, String> disciplineNames =
                disciplineNames(refIds(allStats, StatDimension.DISCIPLINE));

        Map<Long, String> topicNames =
                topicNames(refIds(allStats, StatDimension.TOPIC));

        List<AttemptSummaryResponse> content = attempts.getContent().stream()
                .map(attempt -> {

                    List<AttemptStat> stats = statsByAttempt.getOrDefault(attempt.getId(), List.of());

                    return ResultMapper.toSummary(
                            attempt,
                            stats,
                            names(stats, StatDimension.DISCIPLINE, disciplineNames),
                            names(stats, StatDimension.TOPIC, topicNames)
                    );
                })
                .toList();

        return PageResponse.of(attempts, content);
    }

    // ------------------------------------------------------------------

    private Set<Long> refIds(Collection<AttemptStat> stats, StatDimension dimension) {

        return stats.stream()
                .filter(stat -> stat.getDimension() == dimension)
                .map(AttemptStat::getRefId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
    }

    /** Nomes ordenados e sem repetição; ids que não existem mais são ignorados. */
    private List<String> names(
            Collection<AttemptStat> stats,
            StatDimension dimension,
            Map<Long, String> namesById
    ) {

        return refIds(stats, dimension).stream()
                .map(namesById::get)
                .filter(Objects::nonNull)
                .sorted()
                .toList();
    }

    private Map<Long, String> disciplineNames(Set<Long> ids) {

        return ids.isEmpty()
                ? Map.of()
                : disciplineRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(Discipline::getId, Discipline::getName));
    }

    private Map<Long, String> topicNames(Set<Long> ids) {

        return ids.isEmpty()
                ? Map.of()
                : topicRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(Topic::getId, Topic::getName));
    }
}