package com.studyflow.AI.service;

import com.studyflow.AI.dto.tutor.TutorRequest;
import com.studyflow.AI.dto.tutor.TutorResponse;
import org.springframework.stereotype.Service;

import java.util.Locale;

/**
 * O tutor ainda funciona como um roteador de intenção simples.
 * A persistência e a retomada de estado serão implementadas numa evolução própria do fluxo conversacional.
 */
@Service
public class TutorService {

    public TutorResponse process(TutorRequest request) {
        String message = request.message().trim().toLowerCase(Locale.ROOT);

        if (message.contains("quiz")) {
            return new TutorResponse("""
                    Qual dificuldade?

                    EASY
                    MEDIUM
                    HARD
                    """, "QUIZ_SETUP");
        }

        if (message.contains("flashcard")) {
            return new TutorResponse("""
                    Quantos flashcards deseja?

                    5
                    10
                    20
                    """, "FLASHCARD_SETUP");
        }

        return new TutorResponse("""
                Posso ajudar com:

                • Chat sobre o material
                • Gerar Quiz
                • Gerar Flashcards

                O que deseja fazer?
                """, "CHAT");
    }
}
