package com.agua.admin.usuarios.application.usecase;

import com.agua.admin.usuarios.domain.model.*;
import com.agua.admin.usuarios.domain.valueobject.*;

public interface GestionarUsuarios {
  Usuario consultar(Long id);

  PaginaUsuarios listar(int pagina, int tamano);

  Usuario editar(Long id, String nombre, String apellido, String email, Rol rol, char[] password);

  Usuario cambiarEstado(Long id, EstadoUsuario estado);
}
