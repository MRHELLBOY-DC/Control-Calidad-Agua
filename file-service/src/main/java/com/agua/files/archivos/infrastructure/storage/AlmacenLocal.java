package com.agua.files.archivos.infrastructure.storage;

import static com.agua.files.archivos.domain.exception.ArchivoException.Motivo.*;

import com.agua.files.archivos.domain.exception.ArchivoException;
import com.agua.files.archivos.domain.model.Archivo;
import com.agua.files.archivos.domain.port.*;
import com.agua.files.archivos.infrastructure.persistence.MetadatosJson;
import java.io.*;
import java.nio.file.*;
import java.security.*;
import java.util.*;

public class AlmacenLocal implements AlmacenArchivos {
  private final Path raiz, objetos, temporales, eliminados, papelera;
  private final MetadatosJson metadata;

  public AlmacenLocal(Path ruta, MetadatosJson metadata) {
    try {
      this.raiz = ruta.toAbsolutePath().normalize();
      Files.createDirectories(raiz);
      if (Files.isSymbolicLink(raiz)) throw new IOException();
      this.metadata = metadata;
      objetos = crear("objects");
      temporales = crear("staging");
      eliminados = crear("deleted");
      papelera = crear("trash");
      limpiarPapelera();
      try (var dirs = Files.list(temporales)) {
        dirs.forEach(AlmacenLocal::borrar);
      }
    } catch (IOException e) {
      throw fallo();
    }
  }

  private Path crear(String nombre) throws IOException {
    var p = raiz.resolve(nombre);
    Files.createDirectories(p);
    if (Files.isSymbolicLink(p)) throw new IOException();
    return p;
  }

  private ArchivoException fallo() {
    return new ArchivoException(ALMACENAMIENTO, "Almacenamiento no disponible");
  }

  private void seguro(Path p) throws IOException {
    if (!p.toAbsolutePath().normalize().startsWith(raiz) || Files.isSymbolicLink(p))
      throw new IOException();
  }

  public ArchivoTemporal preparar(InputStream entrada, long maximo) {
    Path carpeta = null;
    try {
      carpeta = Files.createTempDirectory(temporales, "upload-");
      var binario = carpeta.resolve("content");
      var digest = MessageDigest.getInstance("SHA-256");
      long n = 0;
      try (var out = Files.newOutputStream(binario, StandardOpenOption.CREATE_NEW)) {
        byte[] b = new byte[65536];
        int read;
        while ((read = entrada.read(b)) != -1) {
          n += read;
          if (n > maximo) throw new ArchivoException(TAMANO, "Archivo demasiado grande");
          out.write(b, 0, read);
          digest.update(b, 0, read);
        }
      }
      if (n == 0) throw new ArchivoException(INVALIDO, "Archivo vacio");
      return new Temporal(carpeta, binario, n, HexFormat.of().formatHex(digest.digest()));
    } catch (ArchivoException e) {
      borrar(carpeta);
      throw e;
    } catch (Exception e) {
      borrar(carpeta);
      throw fallo();
    }
  }

  public synchronized Archivo publicar(Archivo a, ArchivoTemporal temporal) {
    if (!(temporal instanceof Temporal t)) throw fallo();
    var destino = objetos.resolve(a.id().toString());
    try {
      seguro(destino);
      if (Files.exists(eliminados.resolve(a.id() + ".deleted"), LinkOption.NOFOLLOW_LINKS))
        throw new ArchivoException(CONFLICTO, "Operacion de carga cancelada");
      if (Files.exists(destino, LinkOption.NOFOLLOW_LINKS)) {
        var previo = metadata.leer(destino);
        if (!previo.sha256().equals(a.sha256())
            || !previo.nombreOriginal().equals(a.nombreOriginal())
            || !previo.tipoMime().equals(a.tipoMime())
            || !previo.responsableId().equals(a.responsableId()))
          throw new ArchivoException(CONFLICTO, "Clave de operacion reutilizada con otro archivo");
        return previo;
      }
      Files.move(t.binario, t.carpeta.resolve(a.nombreInterno()));
      metadata.guardar(t.carpeta, a);
      // Nunca se publica metadata antes del contenido. Sin fallback a una copia no atomica.
      Files.move(t.carpeta, destino, StandardCopyOption.ATOMIC_MOVE);
      t.publicado = true;
      return a;
    } catch (ArchivoException e) {
      throw e;
    } catch (IOException e) {
      throw fallo();
    }
  }

  public synchronized Optional<Archivo> buscar(UUID id) {
    try {
      var dir = objetos.resolve(id.toString());
      seguro(dir);
      if (Files.exists(eliminados.resolve(id + ".deleted"), LinkOption.NOFOLLOW_LINKS)
          || !Files.isDirectory(dir, LinkOption.NOFOLLOW_LINKS)) return Optional.empty();
      var a = metadata.leer(dir);
      var binario = dir.resolve(a.nombreInterno());
      seguro(binario);
      if (!Files.isRegularFile(binario, LinkOption.NOFOLLOW_LINKS)
          || Files.size(binario) != a.tamano()) throw fallo();
      return Optional.of(a);
    } catch (IOException e) {
      throw fallo();
    }
  }

  public synchronized InputStream abrir(UUID id) throws IOException {
    var a =
        buscar(id).orElseThrow(() -> new ArchivoException(NO_ENCONTRADO, "Archivo no encontrado"));
    var p = objetos.resolve(id.toString()).resolve(a.nombreInterno());
    seguro(p);
    return Files.newInputStream(p);
  }

  public synchronized void eliminar(UUID id) {
    try {
      // Tombstone durable incluso si la carga aun no respondio. Una carga tardia no puede
      // reaparecer.
      var tombstone = eliminados.resolve(id + ".deleted");
      if (!Files.exists(tombstone, LinkOption.NOFOLLOW_LINKS))
        Files.writeString(tombstone, "ELIMINADO", StandardOpenOption.CREATE_NEW);
      var dir = objetos.resolve(id.toString());
      seguro(dir);
      if (Files.exists(dir, LinkOption.NOFOLLOW_LINKS))
        Files.move(dir, papelera.resolve(id.toString()), StandardCopyOption.ATOMIC_MOVE);
      limpiarPapelera();
      if (Files.exists(papelera.resolve(id.toString()), LinkOption.NOFOLLOW_LINKS)) throw fallo();
      try (var dirs = Files.list(temporales)) {
        dirs.forEach(AlmacenLocal::borrar);
      }
    } catch (IOException e) {
      throw fallo();
    }
  }

  public synchronized void limpiarPapelera() {
    try (var dirs = Files.list(papelera)) {
      dirs.forEach(AlmacenLocal::borrar);
    } catch (IOException ignored) {
    }
  }

  private static void borrar(Path p) {
    if (p == null) return;
    try {
      if (Files.isSymbolicLink(p)) {
        Files.deleteIfExists(p);
        return;
      }
      try (var paths = Files.walk(p)) {
        for (var item : paths.sorted(Comparator.reverseOrder()).toList())
          Files.deleteIfExists(item);
      }
    } catch (IOException ignored) {
    }
  }

  private static class Temporal implements ArchivoTemporal {
    final Path carpeta, binario;
    final long tamano;
    final String hash;
    boolean publicado;

    Temporal(Path carpeta, Path binario, long tamano, String hash) {
      this.carpeta = carpeta;
      this.binario = binario;
      this.tamano = tamano;
      this.hash = hash;
    }

    public InputStream abrir() throws IOException {
      return Files.newInputStream(binario);
    }

    public long tamano() {
      return tamano;
    }

    public String sha256() {
      return hash;
    }

    public void close() {
      if (!publicado) borrar(carpeta);
    }
  }
}
