package it.unina.sidequest.common.api;

import java.util.List;

/** Pagina di risultati con un formato JSON stabile (non quello interno di Spring Data). */
public record PageResponse<T>(List<T> items, int page, int size, long totalItems, int totalPages) {
}
