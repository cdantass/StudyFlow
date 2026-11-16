package com.studyflow.AI.service;

import com.studyflow.AI.dto.common.PageParams;
import com.studyflow.AI.dto.common.PageResponse;
import com.studyflow.AI.dto.study.CreateReportRequest;
import com.studyflow.AI.dto.study.ReportResponse;
import com.studyflow.AI.entity.QuestionReport;
import com.studyflow.AI.entity.User;
import com.studyflow.AI.entity.enums.ReportReason;
import com.studyflow.AI.entity.enums.ReportStatus;
import com.studyflow.AI.infra.exception.BusinessException;
import com.studyflow.AI.infra.exception.NotFoundException;
import com.studyflow.AI.mapper.StudyMapper;
import com.studyflow.AI.repository.AttemptQuestionRepository;
import com.studyflow.AI.repository.AttemptRepository;
import com.studyflow.AI.repository.QuestionReportRepository;
import com.studyflow.AI.repository.QuestionRepository;
import com.studyflow.AI.security.CurrentUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ReportService {

    private static final Set<ReportStatus> OPEN_STATUSES =
            EnumSet.of(ReportStatus.OPEN, ReportStatus.IN_REVIEW);

    private final CurrentUserService currentUserService;

    private final QuestionReportRepository questionReportRepository;

    private final AttemptQuestionRepository attemptQuestionRepository;

    private final AttemptRepository attemptRepository;

    private final QuestionRepository questionRepository;

    /**
     * Abre uma contestação. O aluno só contesta questões que já viu e mantém
     * no máximo uma contestação aberta por questão (o banco também garante isso).
     */
    @Transactional
    public ReportResponse create(Long questionId, CreateReportRequest request) {

        User user = currentUserService.getCurrentUser();

        String comment = request.comment() == null || request.comment().isBlank()
                ? null
                : request.comment().trim();

        if (request.reason() == ReportReason.OTHER && comment == null) {
            throw new IllegalArgumentException("Comment is required when the reason is OTHER");
        }

        if (!attemptQuestionRepository.existsByAttemptUserIdAndQuestionId(user.getId(), questionId)) {
            throw new NotFoundException("Question not found");
        }

        if (request.attemptId() != null) {

            attemptRepository.findByIdAndUserId(request.attemptId(), user.getId())
                    .orElseThrow(() -> new NotFoundException("Attempt not found"));

            if (!attemptQuestionRepository.existsByAttemptIdAndQuestionId(request.attemptId(), questionId)) {
                throw new NotFoundException("Question not found in this attempt");
            }
        }

        if (questionReportRepository.existsByUserIdAndQuestionIdAndStatusIn(
                user.getId(), questionId, OPEN_STATUSES)) {

            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "REPORT_ALREADY_OPEN",
                    "You already have an open report for this question",
                    Map.of("questionId", questionId)
            );
        }

        QuestionReport report = new QuestionReport();

        report.setUser(user);
        report.setQuestion(questionRepository.getReferenceById(questionId));
        report.setAttemptId(request.attemptId());
        report.setReason(request.reason());
        report.setComment(comment);
        report.setStatus(ReportStatus.OPEN);

        return StudyMapper.toReport(questionReportRepository.save(report));
    }

    @Transactional(readOnly = true)
    public PageResponse<ReportResponse> listMine(int page, int size) {

        User user = currentUserService.getCurrentUser();

        Page<QuestionReport> result = questionReportRepository
                .findByUserIdOrderByCreatedAtDesc(user.getId(), PageParams.of(page, size));

        return PageResponse.of(
                result,
                result.getContent().stream().map(StudyMapper::toReport).toList()
        );
    }
}