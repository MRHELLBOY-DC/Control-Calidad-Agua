package com.agua.admin.shared.infrastructure.persistence;

import com.agua.admin.shared.domain.model.Pagina;
import com.agua.admin.shared.domain.valueobject.*;
import java.util.function.Function;
import org.springframework.data.domain.*;

public final class ConsultasCatalogo {
  private ConsultasCatalogo() {}

  public static Pageable paginacion(Paginacion p) {
    return PageRequest.of(p.pagina(), p.tamano(), Sort.by("id"));
  }

  public static String patron(String nombre) {
    return "%" + nombre.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
  }

  public static <E, D> Pagina<D> map(Page<E> page, Paginacion p, Function<E, D> mapper) {
    return new Pagina<>(
        page.getContent().stream().map(mapper).toList(),
        p.pagina(),
        p.tamano(),
        page.getTotalElements());
  }
}
