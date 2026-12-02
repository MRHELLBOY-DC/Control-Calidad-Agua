package com.agua.admin.localidades.application.service;

import com.agua.admin.localidades.application.usecase.GestionarMunicipios;
import com.agua.admin.localidades.domain.model.Municipio;
import com.agua.admin.localidades.domain.port.*;
import com.agua.admin.shared.domain.exception.*;
import com.agua.admin.shared.domain.model.Pagina;
import com.agua.admin.shared.domain.valueobject.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class GestionarMunicipiosService implements GestionarMunicipios {
  private final MunicipioRepository repository;
  private final DepartamentoRepository padres;

  public GestionarMunicipiosService(MunicipioRepository repository, DepartamentoRepository padres) {
    this.repository = repository;
    this.padres = padres;
  }

  public Municipio registrar(String nombre, Long departamentoId) {
    var modelo = new Municipio(null, nombre, departamentoId);
    padres
        .buscarPorId(departamentoId)
        .orElseThrow(() -> new RecursoNoEncontradoException("Departamento no encontrado"));
    if (repository.existeNombre(modelo.nombre(), departamentoId, modelo.id()))
      throw new ConflictoRecursoException("Municipio duplicado en su ambito");
    return repository.guardar(modelo);
  }

  public Municipio editar(Long id, String nombre, Long departamentoId) {
    consultar(id);
    var modelo = new Municipio(id, nombre, departamentoId);
    padres
        .buscarPorId(departamentoId)
        .orElseThrow(() -> new RecursoNoEncontradoException("Departamento no encontrado"));
    if (repository.existeNombre(modelo.nombre(), departamentoId, modelo.id()))
      throw new ConflictoRecursoException("Municipio duplicado en su ambito");
    return repository.guardar(modelo);
  }

  @Transactional(readOnly = true)
  public Municipio consultar(Long id) {
    Validaciones.referencia(id);
    return repository
        .buscarPorId(id)
        .orElseThrow(() -> new RecursoNoEncontradoException("Municipio no encontrado"));
  }

  @Transactional(readOnly = true)
  public Pagina<Municipio> listar(Long departamentoId, String nombre, Paginacion paginacion) {
    if (departamentoId != null) Validaciones.referencia(departamentoId);
    return repository.listar(departamentoId, NombreGeografico.filtro(nombre), paginacion);
  }
}
