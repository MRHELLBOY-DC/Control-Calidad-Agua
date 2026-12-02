package com.agua.admin.portalpublico.domain.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

/** Proyecciones expresas sin usuarios ni metadatos internos. */
public final class LecturasPublicas {
  private LecturasPublicas() {}

  public record Localidad(Long id, String nombre, Long padreId) {}

  public record ArchivoVisible(Long id, String nombreOriginal, String tipoMime, long tamano) {}

  public record Cuerpo(
      Long id,
      String nombre,
      String tipo,
      String descripcion,
      Localidad departamento,
      Localidad municipio,
      Localidad comunidad,
      BigDecimal latitud,
      BigDecimal longitud,
      ArchivoVisible imagenPrincipal,
      String estado,
      LocalDateTime fechaUltimoMuestreo,
      Long ultimaPublicacionId) {}

  public record PublicacionVisible(
      Long id,
      Long muestreoId,
      Long cuerpoAguaId,
      String titulo,
      String articulo,
      LocalDateTime publicadoEn,
      LocalDateTime actualizadoEn,
      LocalDateTime fechaMuestreo,
      BigDecimal ntu,
      String clasificacion,
      BigDecimal ancho,
      BigDecimal profundidadMedia,
      BigDecimal velocidadMedia,
      BigDecimal areaTransversal,
      BigDecimal caudal) {}

  public record Historico(
      Long publicacionId,
      String titulo,
      LocalDateTime fechaMuestreo,
      BigDecimal ntu,
      String clasificacion,
      BigDecimal caudal) {}

  public record Estadisticas(
      long departamentos,
      long municipios,
      long comunidades,
      long cuerposAgua,
      long publicaciones,
      long cuerposConMuestreos,
      Map<String, Long> distribucion) {
    public Estadisticas {
      distribucion = Map.copyOf(distribucion);
    }
  }

  public record DetallePublicacion(
      PublicacionVisible publicacion, List<ArchivoVisible> evidencias) {
    public DetallePublicacion {
      evidencias = List.copyOf(evidencias);
    }
  }

  public record DetalleCuerpo(
      Cuerpo cuerpo,
      PublicacionVisible ultimoAnalisis,
      List<ArchivoVisible> evidencias,
      List<ArchivoVisible> galeria,
      com.agua.admin.shared.domain.model.Pagina<Historico> historial) {
    public DetalleCuerpo {
      evidencias = List.copyOf(evidencias);
      galeria = List.copyOf(galeria);
    }
  }
}
