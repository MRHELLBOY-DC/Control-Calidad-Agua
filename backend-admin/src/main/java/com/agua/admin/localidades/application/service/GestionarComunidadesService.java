package com.agua.admin.localidades.application.service;

import com.agua.admin.localidades.application.usecase.GestionarComunidades;
import com.agua.admin.localidades.domain.model.Comunidad;
import com.agua.admin.localidades.domain.port.*;
import com.agua.admin.shared.domain.exception.*;
import com.agua.admin.shared.domain.model.Pagina;
import com.agua.admin.shared.domain.valueobject.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class GestionarComunidadesService implements GestionarComunidades {
  private final ComunidadRepository repository;
  private final MunicipioRepository padres;

  public GestionarComunidadesService(ComunidadRepository repository, MunicipioRepository padres) {
    this.repository = repository;
    this.padres = padres;
  }

  public Comunidad registrar(String nombre, Long municipioId) {
    var modelo = new Comunidad(null, nombre, municipioId);
    padres
        .buscarPorId(municipioId)
        .orElseThrow(() -> new RecursoNoEncontradoException("Municipio no encontrado"));
    if (repository.existeNombre(modelo.nombre(), municipioId, modelo.id()))
      throw new ConflictoRecursoException("Comunidad duplicado en su ambito");
    return repository.guardar(modelo);
  }

  public Comunidad editar(Long id, String nombre, Long municipioId) {
    consultar(id);
    var modelo = new Comunidad(id, nombre, municipioId);
    padres
        .buscarPorId(municipioId)
        .orElseThrow(() -> new RecursoNoEncontradoException("Municipio no encontrado"));
    if (repository.existeNombre(modelo.nombre(), municipioId, modelo.id()))
      throw new ConflictoRecursoException("Comunidad duplicado en su ambito");
    return repository.guardar(modelo);
  }

  @Transactional(readOnly = true)
  public Comunidad consultar(Long id) {
    Validaciones.referencia(id);
    return repository
        .buscarPorId(id)
        .orElseThrow(() -> new RecursoNoEncontradoException("Comunidad no encontrado"));
  }

  @Transactional(readOnly = true)
  public Pagina<Comunidad> listar(
      Long departamentoId, Long municipioId, String nombre, Paginacion paginacion) {
    if (departamentoId != null) Validaciones.referencia(departamentoId);
    if (municipioId != null) Validaciones.referencia(municipioId);
    return repository.listar(
        departamentoId, municipioId, NombreGeografico.filtro(nombre), paginacion);
  }
}
