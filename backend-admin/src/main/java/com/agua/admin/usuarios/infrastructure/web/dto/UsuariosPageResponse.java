package com.agua.admin.usuarios.infrastructure.web.dto;

import com.agua.admin.usuarios.domain.model.PaginaUsuarios;
import java.util.List;

public record UsuariosPageResponse(
    List<UsuarioResponse> content, int page, int size, long totalElements, long totalPages) {
  public static UsuariosPageResponse de(PaginaUsuarios p) {
    return new UsuariosPageResponse(
        p.elementos().stream().map(UsuarioResponse::de).toList(),
        p.pagina(),
        p.tamano(),
        p.total(),
        (p.total() + p.tamano() - 1) / p.tamano());
  }
}
