package com.agua.admin.salidascampo.domain.port;

import com.agua.admin.salidascampo.domain.model.SalidaCampo;
import java.util.Optional;

public interface SalidaCampoRepository {
  SalidaCampo guardar(SalidaCampo modelo);

  Optional<SalidaCampo> buscarPorId(Long id);

  java.util.Optional<SalidaCampo> bloquearPorId(Long id);

  void eliminar(Long id);

  SalidaCampo cambiarEstado(
      Long id, com.agua.admin.salidascampo.domain.valueobject.EstadoSalida estado);

  Optional<SalidaCampo> buscarAsignadaPorId(Long id, Long tecnicoId);

  com.agua.admin.shared.domain.model.Pagina<SalidaCampo> listar(
      com.agua.admin.salidascampo.domain.valueobject.FiltroSalidasCampo filtro,
      com.agua.admin.shared.domain.valueobject.Paginacion paginacion,
      com.agua.admin.salidascampo.domain.valueobject.OrdenSalidas orden);

  com.agua.admin.shared.domain.model.Pagina<SalidaCampo> listarAsignadas(
      Long tecnicoId,
      com.agua.admin.salidascampo.domain.valueobject.FiltroSalidasTecnico filtro,
      com.agua.admin.shared.domain.valueobject.Paginacion paginacion,
      com.agua.admin.salidascampo.domain.valueobject.OrdenSalidas orden);
}
