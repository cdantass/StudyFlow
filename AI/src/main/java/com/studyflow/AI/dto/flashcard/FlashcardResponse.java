package com.studyflow.AI.dto.flashcard;

import com.studyflow.AI.entity.Flashcard;

public record FlashcardResponse(
        Long id,
        String question,
        String answer
) {

    public FlashcardResponse(
            Flashcard flashcard
    ) {

        this(
                flashcard.getId(),
                flashcard.getQuestion(),
                flashcard.getAnswer()
        );
    }
}

