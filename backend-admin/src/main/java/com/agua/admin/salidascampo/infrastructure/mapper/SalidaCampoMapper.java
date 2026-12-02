package com.agua.admin.salidascampo.infrastructure.mapper;

import com.agua.admin.cuerposagua.infrastructure.entity.CuerpoAguaEntity;
import com.agua.admin.salidascampo.domain.model.SalidaCampo;
import com.agua.admin.salidascampo.domain.valueobject.PeriodoSalida;
import com.agua.admin.salidascampo.infrastructure.entity.SalidaCampoEntity;
import com.agua.admin.usuarios.infrastructure.entity.UsuarioEntity;
import com.agua.admin.usuarios.infrastructure.mapper.UsuarioMapper;
import jakarta.persistence.EntityManager;
import java.util.stream.Collectors;

public final class SalidaCampoMapper {
  private SalidaCampoMapper() {}

  public static SalidaCampo aDominio(SalidaCampoEntity e, long conteo) {
    return new SalidaCampo(
        e.getId(),
        e.getDescripcion(),
        new PeriodoSalida(e.getFechaInicio(), e.getFechaFin()),
        e.getEstado(),
        UsuarioMapper.aDominio(e.getAdministrador()),
        e.getTecnicos().stream().map(UsuarioMapper::aDominio).collect(Collectors.toSet()),
        e.getCuerposAgua().stream().map(CuerpoAguaEntity::getId).collect(Collectors.toSet()),
        conteo,
        e.getCreadoEn(),
        e.getActualizadoEn());
  }

  public static void copiar(SalidaCampo m, SalidaCampoEntity e, EntityManager em) {
    e.setDescripcion(m.descripcion());
    e.setFechaInicio(m.periodo().inicio());
    e.setFechaFin(m.periodo().fin());
    e.setEstado(m.estado());
    e.setAdministrador(em.getReference(UsuarioEntity.class, m.administrador().id()));
    e.setTecnicos(
        m.tecnicos().stream()
            .map(t -> em.getReference(UsuarioEntity.class, t.id()))
            .collect(Collectors.toSet()));
    e.setCuerposAgua(
        m.cuerposAguaIds().stream()
            .map(id -> em.getReference(CuerpoAguaEntity.class, id))
            .collect(Collectors.toSet()));
  }
}
