package com.agua.admin.usuarios.domain.port;

import com.agua.admin.usuarios.domain.model.Usuario;
import com.agua.admin.usuarios.domain.valueobject.CorreoElectronico;
import java.util.Optional;

public interface UsuarioRepository {
  Optional<Usuario> buscarPorCorreo(CorreoElectronico correo);

  Optional<Usuario> bloquearPorCorreo(CorreoElectronico correo);

  Optional<Usuario> bloquearPorId(Long id);

  com.agua.admin.usuarios.domain.model.PaginaUsuarios listar(int pagina, int tamano);

  long contar();

  Usuario guardar(Usuario modelo);

  Optional<Usuario> buscarPorId(Long id);

  boolean existeCorreo(com.agua.admin.usuarios.domain.valueobject.CorreoElectronico correo);

  java.util.List<Usuario> buscarPorIds(java.util.Set<Long> ids);
}
