package com.agua.admin.localidades.application.service;

import com.agua.admin.localidades.application.usecase.GestionarDepartamentos;
import com.agua.admin.localidades.domain.model.Departamento;
import com.agua.admin.localidades.domain.port.*;
import com.agua.admin.shared.domain.exception.*;
import com.agua.admin.shared.domain.model.Pagina;
import com.agua.admin.shared.domain.valueobject.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class GestionarDepartamentosService implements GestionarDepartamentos {
  private final DepartamentoRepository repository;

  public GestionarDepartamentosService(DepartamentoRepository repository) {
    this.repository = repository;
  }

  public Departamento registrar(String nombre) {
    var modelo = new Departamento(null, nombre);
    if (repository.existeNombre(modelo.nombre(), modelo.id()))
      throw new ConflictoRecursoException("Departamento duplicado en su ambito");
    return repository.guardar(modelo);
  }

  public Departamento editar(Long id, String nombre) {
    consultar(id);
    var modelo = new Departamento(id, nombre);
    if (repository.existeNombre(modelo.nombre(), modelo.id()))
      throw new ConflictoRecursoException("Departamento duplicado en su ambito");
    return repository.guardar(modelo);
  }

  @Transactional(readOnly = true)
  public Departamento consultar(Long id) {
    Validaciones.referencia(id);
    return repository
        .buscarPorId(id)
        .orElseThrow(() -> new RecursoNoEncontradoException("Departamento no encontrado"));
  }

  @Transactional(readOnly = true)
  public Pagina<Departamento> listar(String nombre, Paginacion paginacion) {
    return repository.listar(NombreGeografico.filtro(nombre), paginacion);
  }
}
