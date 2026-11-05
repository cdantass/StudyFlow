package com.studyflow.AI.service;

import com.studyflow.AI.chat.TutorSession;
import com.studyflow.AI.dto.tutor.TutorRequest;
import com.studyflow.AI.dto.tutor.TutorResponse;
import com.studyflow.AI.repository.TutorSessionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class TutorService {

    private final TutorSessionRepository sessionRepository;

    public TutorResponse process(
            TutorRequest request
    ) {

        TutorSession session =
                sessionRepository
                        .findByUserIdAndSubjectId(
                                request.userId(),
                                request.subjectId()
                        )
                        .orElse(null);

        String message =
                request.message()
                        .toLowerCase();

        if (
                message.contains("quiz")
        ) {

            return new TutorResponse(
                    """
                    Qual dificuldade?

                    EASY
                    MEDIUM
                    HARD
                    """,
                    "QUIZ_SETUP"
            );
        }

        if (
                message.contains("flashcard")
        ) {

            return new TutorResponse(
                    """
                    Quantos flashcards deseja?

                    5
                    10
                    20
                    """,
                    "FLASHCARD_SETUP"
            );
        }

        return new TutorResponse(
                """
                Posso ajudar com:

                • Chat sobre o material

                • Gerar Quiz

                • Gerar Flashcards

                O que deseja fazer?
                """,
                "CHAT"
        );
    }
}