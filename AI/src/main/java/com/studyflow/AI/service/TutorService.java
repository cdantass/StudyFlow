package com.studyflow.AI.service;

import com.studyflow.AI.chat.SessionMode;
import com.studyflow.AI.dto.tutor.TutorRequest;
import com.studyflow.AI.dto.tutor.TutorResponse;
import com.studyflow.AI.entity.Subject;
import com.studyflow.AI.infra.exception.NotFoundException;
import com.studyflow.AI.security.CurrentUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class TutorService {

    private final SubjectOwnershipService ownershipService;

    private final CurrentUserService currentUserService;

    public TutorResponse process(TutorRequest request) {

        Subject subject = ownershipService.validateOwner(request.subjectId());

        if (!currentUserService.getCurrentUser().getId().equals(request.userId())) {
            throw new NotFoundException("User not found");
        }

        String text = normalize(request.message());

        SessionMode mode;
        String message;

        if (containsAny(text, "quiz", "questao", "questoes", "prova", "simulado")) {
            mode = SessionMode.QUIZ_SETUP;
            message = "Posso gerar um quiz de \"" + subject.getTitle() + "\". "
                    + "Use POST /subjects/" + subject.getId() + "/adaptive-quiz "
                    + "com a quantidade e a dificuldade (EASY, MEDIUM ou HARD).";
        } else if (containsAny(text, "flashcard", "flashcards", "cartao", "cartoes", "revisar")) {
            mode = SessionMode.FLASHCARD_SETUP;
            message = "Posso gerar flashcards de \"" + subject.getTitle() + "\". "
                    + "Use POST /subjects/" + subject.getId() + "/flashcards com a quantidade desejada.";
        } else {
            mode = SessionMode.CHAT;
            message = "Vamos conversar sobre \"" + subject.getTitle() + "\". "
                    + "Crie uma sessão em POST /chat/sessions e envie suas perguntas.";
        }

        return new TutorResponse(message, mode.name());
    }

    private boolean containsAny(String text, String... words) {
        for (String word : words) {
            if (text.contains(word)) {
                return true;
            }
        }
        return false;
    }

    private String normalize(String text) {
        return Normalizer.normalize(text == null ? "" : text, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
    }
}