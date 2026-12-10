package it.unina.sidequest.common.api;

import org.springframework.data.domain.Page;

import java.util.List;

/** Pagina di risultati con un formato JSON stabile (non quello interno di Spring Data). */
public record PageResponse<T>(List<T> items, int page, int size, long totalItems, int totalPages) {

    /** Pagina piu' alta richiedibile: oltre, l'offset non starebbe in un intero e la query fallirebbe. */
    public static final int MAX_PAGE = 1_000_000;

    public static <T> PageResponse<T> of(Page<T> page) {
        return new PageResponse<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }
}
