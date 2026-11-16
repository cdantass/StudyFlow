package com.studyflow.AI.dto.common;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

public final class PageParams {

    public static final int MAX_SIZE = 50;

    private PageParams() {
    }

    /** Página não negativa; tamanho limitado a 1–50. */
    public static Pageable of(int page, int size) {

        if (page < 0) {
            throw new IllegalArgumentException("Page must be zero or greater");
        }

        return PageRequest.of(page, Math.min(Math.max(size, 1), MAX_SIZE));
    }
}