package com.agua.admin.shared.infrastructure.web.dto;

import com.agua.admin.shared.domain.model.Pagina;
import java.util.List;
import java.util.function.Function;

public record PaginaResponse<T>(
    List<T> content, int page, int size, long totalElements, long totalPages) {
  public static <D, T> PaginaResponse<T> de(Pagina<D> pagina, Function<D, T> mapper) {
    return new PaginaResponse<>(
        pagina.contenido().stream().map(mapper).toList(),
        pagina.pagina(),
        pagina.tamano(),
        pagina.total(),
        (pagina.total() + pagina.tamano() - 1) / pagina.tamano());
  }
}
