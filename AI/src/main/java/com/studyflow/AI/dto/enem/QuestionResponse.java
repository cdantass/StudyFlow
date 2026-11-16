package com.studyflow.AI.dto.enem;

import com.studyflow.AI.entity.EnemQuestion;

public record QuestionResponse(

        Long id,

        Integer year,

        String area,

        String topic,

        String difficulty,

        String statement,

        String supportingText,

        String imageUrl,

        String optionA,

        String optionB,

        String optionC,

        String optionD,

        String optionE,

        String source

) {

    public QuestionResponse(
            EnemQuestion question
    ) {

        this(
                question.getId(),
                question.getYear(),
                question.getArea().name(),
                question.getTopic(),
                question.getDifficulty().name(),
                question.getStatement(),
                question.getSupportingText(),
                question.getImageUrl(),
                question.getOptionA(),
                question.getOptionB(),
                question.getOptionC(),
                question.getOptionD(),
                question.getOptionE(),
                question.getSource()
        );
    }
}