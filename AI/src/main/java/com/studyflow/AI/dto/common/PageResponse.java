package com.studyflow.AI.dto.common;

import org.springframework.data.domain.Page;

import java.util.List;

/** Página estável para o frontend (evita serializar PageImpl diretamente). */
public record PageResponse<T>(

        List<T> content,

        int page,

        int size,

        long totalElements,

        int totalPages

) {

    public static <T> PageResponse<T> of(Page<?> page, List<T> content) {

        return new PageResponse<>(
                content,
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages()
        );
    }
}