package com.agua.admin.salidascampo.domain.model;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

import com.agua.admin.salidascampo.domain.valueobject.EstadoSalida;
import com.agua.admin.salidascampo.domain.valueobject.PeriodoSalida;
import com.agua.admin.usuarios.domain.model.Usuario;
import java.util.Set;

public record SalidaCampo(
    Long id,
    String descripcion,
    PeriodoSalida periodo,
    EstadoSalida estado,
    Usuario administrador,
    Set<Usuario> tecnicos,
    Set<Long> cuerposAguaIds,
    long muestreosRegistrados,
    java.time.LocalDateTime creadoEn,
    java.time.LocalDateTime actualizadoEn) {
  public SalidaCampo {
    identidad(id);
    exigir((creadoEn == null) == (actualizadoEn == null), "Fechas de auditoria incompletas");
    if (creadoEn != null)
      exigir(!actualizadoEn.isBefore(creadoEn), "Actualizacion anterior a creacion");
    descripcion = texto(descripcion, 2000, "Descripcion");
    requerido(periodo);
    requerido(estado);
    requerido(administrador);
    exigir(
        administrador.rol() == com.agua.admin.usuarios.domain.valueobject.Rol.ADMINISTRADOR,
        "Administrador requerido");
    referencia(administrador.id());
    tecnicos = Set.copyOf(requerido(tecnicos));
    cuerposAguaIds = Set.copyOf(requerido(cuerposAguaIds));
    exigir(
        !tecnicos.isEmpty() && !cuerposAguaIds.isEmpty(),
        "Se requieren tecnicos y cuerpos de agua");
    tecnicos.forEach(
        t -> {
          referencia(t.id());
          exigir(
              t.rol() == com.agua.admin.usuarios.domain.valueobject.Rol.TECNICO,
              "Solo tecnicos asignados");
        });
    exigir(
        tecnicos.stream().map(Usuario::id).distinct().count() == tecnicos.size(),
        "Tecnico duplicado");
    cuerposAguaIds.forEach(com.agua.admin.shared.domain.valueobject.Validaciones::referencia);
    exigir(muestreosRegistrados >= 0, "Conteo de muestreos invalido");
  }

  public void exigirEditable() {
    if (muestreosRegistrados != 0)
      throw new com.agua.admin.salidascampo.domain.exception.SalidaBloqueadaException(
          "La salida tiene muestreos: no se puede editar");
    if (estado.terminal())
      throw new com.agua.admin.salidascampo.domain.exception.SalidaBloqueadaException(
          "Una salida cerrada no se puede editar");
  }

  public void exigirEliminable() {
    if (muestreosRegistrados != 0)
      throw new com.agua.admin.salidascampo.domain.exception.SalidaBloqueadaException(
          "La salida tiene muestreos: no se puede eliminar");
  }

  public SalidaCampo editar(
      String descripcion,
      PeriodoSalida periodo,
      EstadoSalida estado,
      Set<Usuario> tecnicos,
      Set<Long> cuerpos) {
    exigirEditable();
    this.estado.exigirTransicion(estado);
    tecnicos.forEach(Usuario::exigirTecnicoActivo);
    return new SalidaCampo(
        id,
        descripcion,
        periodo,
        estado,
        administrador,
        tecnicos,
        cuerpos,
        muestreosRegistrados,
        creadoEn,
        actualizadoEn);
  }

  public void validarMuestreo(Usuario tecnico, Long cuerpoId) {
    requerido(tecnico).exigirTecnicoActivo();
    exigir(
        tecnicos.stream().anyMatch(t -> t.id().equals(tecnico.id())),
        "Tecnico no asignado a la salida");
    exigir(cuerposAguaIds.contains(cuerpoId), "Cuerpo de agua no asignado a la salida");
    exigir(!estado.terminal(), "Una salida cancelada o finalizada no admite nuevos muestreos");
  }

  public SalidaCampo(
      Long id,
      String descripcion,
      PeriodoSalida periodo,
      EstadoSalida estado,
      Usuario administrador,
      Set<Usuario> tecnicos,
      Set<Long> cuerpos,
      long muestreos) {
    this(id, descripcion, periodo, estado, administrador, tecnicos, cuerpos, muestreos, null, null);
  }

  public static SalidaCampo programar(
      com.agua.admin.salidascampo.domain.valueobject.PlanSalida plan,
      Usuario admin,
      java.util.Collection<Usuario> tecnicos,
      java.time.LocalDateTime ahora) {
    admin.exigirAdministradorActivo();
    tecnicos.forEach(Usuario::exigirTecnicoActivo);
    var ids = tecnicos.stream().map(Usuario::id).collect(java.util.stream.Collectors.toSet());
    exigir(
        ids.size() == tecnicos.size() && ids.equals(Set.copyOf(plan.tecnicosIds())),
        "Resolucion de tecnicos incompleta o duplicada");
    return new SalidaCampo(
        null,
        plan.descripcion(),
        plan.periodo(),
        EstadoSalida.PROGRAMADA,
        admin,
        Set.copyOf(tecnicos),
        Set.copyOf(plan.cuerposAguaIds()),
        0,
        ahora,
        ahora);
  }

  public SalidaCampo editarPlan(
      com.agua.admin.salidascampo.domain.valueobject.PlanSalida plan,
      java.util.Collection<Usuario> nuevos,
      java.time.LocalDateTime ahora) {
    exigirEditable();
    nuevos.forEach(Usuario::exigirTecnicoActivo);
    var ids = nuevos.stream().map(Usuario::id).collect(java.util.stream.Collectors.toSet());
    exigir(
        ids.size() == nuevos.size() && ids.equals(Set.copyOf(plan.tecnicosIds())),
        "Resolucion de tecnicos incompleta o duplicada");
    return new SalidaCampo(
        id,
        plan.descripcion(),
        plan.periodo(),
        estado,
        administrador,
        Set.copyOf(nuevos),
        Set.copyOf(plan.cuerposAguaIds()),
        muestreosRegistrados,
        creadoEn == null ? ahora : creadoEn,
        ahora);
  }

  public SalidaCampo cambiarEstado(EstadoSalida nuevo, java.time.LocalDateTime ahora) {
    estado.exigirTransicion(nuevo);
    if (estado == nuevo) return this;
    return new SalidaCampo(
        id,
        descripcion,
        periodo,
        nuevo,
        administrador,
        tecnicos,
        cuerposAguaIds,
        muestreosRegistrados,
        creadoEn == null ? ahora : creadoEn,
        ahora);
  }

  public void exigirAsignado(Usuario tecnico) {
    tecnico.exigirTecnicoActivo();
    if (tecnicos.stream().noneMatch(t -> t.id().equals(tecnico.id())))
      throw new com.agua.admin.shared.domain.exception.RecursoNoEncontradoException(
          "Salida de campo no encontrada");
  }
}
