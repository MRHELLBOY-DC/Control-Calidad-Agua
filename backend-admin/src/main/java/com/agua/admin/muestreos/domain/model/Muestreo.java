package com.agua.admin.muestreos.domain.model;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

import com.agua.admin.muestreos.domain.valueobject.EstadoMuestreo;
import com.agua.admin.salidascampo.domain.model.SalidaCampo;
import com.agua.admin.usuarios.domain.model.Usuario;
import java.time.LocalDateTime;

public record Muestreo(
    Long id,
    LocalDateTime fechaHora,
    String observaciones,
    Long tecnicoId,
    Long cuerpoAguaId,
    Long salidaCampoId,
    EstadoMuestreo estado,
    LocalDateTime creadoEn,
    LocalDateTime actualizadoEn) {
  public Muestreo {
    identidad(id);
    requerido(fechaHora);
    referencia(tecnicoId);
    referencia(cuerpoAguaId);
    referencia(salidaCampoId);
    requerido(estado);
    exigir(
        observaciones == null || observaciones.length() <= 2000,
        "Observaciones demasiado extensas");
    exigir((creadoEn == null) == (actualizadoEn == null), "Auditoria incompleta");
    if (creadoEn != null) exigir(!actualizadoEn.isBefore(creadoEn), "Auditoria invalida");
  }

  public Muestreo(
      Long id,
      LocalDateTime fechaHora,
      String obs,
      Long tecnico,
      Long cuerpo,
      Long salida,
      EstadoMuestreo estado) {
    this(id, fechaHora, obs, tecnico, cuerpo, salida, estado, null, null);
  }

  public static void validarFecha(SalidaCampo salida, LocalDateTime fecha) {
    requerido(fecha);
    exigir(
        fecha.getYear() >= 1000 && fecha.getYear() <= 9999 && fecha.getNano() % 1000 == 0,
        "Fecha fuera de precision MySQL DATETIME(6)");
    var dia = fecha.toLocalDate();
    exigir(
        !dia.isBefore(salida.periodo().inicio()) && !dia.isAfter(salida.periodo().fin()),
        "Fecha del muestreo fuera del periodo de la salida");
  }

  public static Muestreo registrar(
      SalidaCampo salida, Usuario tecnico, Long cuerpoId, LocalDateTime fecha, String obs) {
    salida.validarMuestreo(tecnico, cuerpoId);
    validarFecha(salida, fecha);
    return new Muestreo(
        null, fecha, obs, tecnico.id(), cuerpoId, referencia(salida.id()), EstadoMuestreo.BORRADOR);
  }

  public void exigirPropietario(Usuario tecnico) {
    tecnico.exigirTecnicoActivo();
    if (!tecnicoId.equals(tecnico.id()))
      throw new com.agua.admin.shared.domain.exception.RecursoNoEncontradoException(
          "Muestreo no encontrado");
  }

  public Muestreo editar(
      LocalDateTime fecha, String obs, SalidaCampo salida, Usuario tecnico, LocalDateTime ahora) {
    exigirPropietario(tecnico);
    estado.exigirEditable();
    exigir(salidaCampoId.equals(salida.id()), "No se permite reasignar el muestreo");
    salida.exigirAsignado(tecnico);
    exigir(salida.cuerposAguaIds().contains(cuerpoAguaId), "Cuerpo no asignado");
    validarFecha(salida, fecha);
    return new Muestreo(
        id, fecha, obs, tecnicoId, cuerpoAguaId, salidaCampoId, estado, creadoEn, ahora);
  }

  public Muestreo enviarRevision(AnalisisTurbidez t, AnalisisCaudal c, LocalDateTime ahora) {
    estado.exigirTransicion(EstadoMuestreo.PENDIENTE_REVISION);
    exigir(
        t != null && c != null, "Ambos analisis completos son obligatorios para enviar a revision");
    exigir(id.equals(t.muestreoId()) && id.equals(c.muestreoId()), "Analisis de otro muestreo");
    return cambiar(EstadoMuestreo.PENDIENTE_REVISION, ahora);
  }

  public Muestreo revisar(
      Usuario admin, EstadoMuestreo destino, String motivo, LocalDateTime ahora) {
    admin.exigirAdministradorActivo();
    exigir(
        destino == EstadoMuestreo.APROBADO || destino == EstadoMuestreo.OBSERVADO,
        "Resultado de revision invalido");
    if (destino == EstadoMuestreo.OBSERVADO) texto(motivo, 2000, "Motivo");
    return cambiar(destino, ahora);
  }

  private Muestreo cambiar(EstadoMuestreo siguiente, LocalDateTime ahora) {
    estado.exigirTransicion(siguiente);
    return new Muestreo(
        id,
        fechaHora,
        observaciones,
        tecnicoId,
        cuerpoAguaId,
        salidaCampoId,
        siguiente,
        creadoEn,
        ahora);
  }

  public Muestreo publicar() {
    return cambiar(EstadoMuestreo.PUBLICADO, actualizadoEn);
  }

  public Muestreo retirarPublicacion(LocalDateTime fecha) {
    estado.exigirTransicion(EstadoMuestreo.APROBADO);
    return cambiar(EstadoMuestreo.APROBADO, fecha);
  }
}
