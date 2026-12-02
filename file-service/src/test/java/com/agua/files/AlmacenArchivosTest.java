package com.agua.files;

import static org.junit.jupiter.api.Assertions.*;

import com.agua.files.archivos.application.service.GestionarArchivosService;
import com.agua.files.archivos.domain.exception.ArchivoException;
import com.agua.files.archivos.domain.model.*;
import com.agua.files.archivos.infrastructure.persistence.MetadatosJson;
import com.agua.files.archivos.infrastructure.storage.*;
import java.io.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;

class AlmacenArchivosTest {
  @TempDir Path root;
  AlmacenLocal almacen;
  GestionarArchivosService servicio;

  static byte[] bytes(String ext) throws IOException {
    try (var in = AlmacenArchivosTest.class.getResourceAsStream("/media/agua." + ext)) {
      return in.readAllBytes();
    }
  }

  @BeforeEach
  void preparar() {
    almacen = new AlmacenLocal(root, new MetadatosJson());
    servicio = service(almacen, 10 * 1024 * 1024, 100 * 1024 * 1024);
  }

  GestionarArchivosService service(AlmacenLocal a, long i, long v) {
    return new GestionarArchivosService(
        a,
        new InspectorMultimedia(25_000_000),
        Clock.fixed(Instant.parse("2026-11-29T14:00:00Z"), ZoneOffset.UTC),
        i,
        v);
  }

  @ParameterizedTest
  @CsvSource({
    "jpg,image/jpeg",
    "png,image/png",
    "webp,image/webp",
    "mp4,video/mp4",
    "webm,video/webm"
  })
  void cargaRealTodosLosFormatos(String ext, String mime) throws Exception {
    byte[] b = bytes(ext);
    var a = servicio.subir(null, "rio." + ext, mime, 2L, new ByteArrayInputStream(b));
    assertEquals(4, a.id().version());
    assertEquals(b.length, a.tamano());
    assertEquals(mime, a.tipoMime());
    assertArrayEquals(b, servicio.abrir(a.id()).readAllBytes());
    assertEquals(a, servicio.metadata(a.id()));
    assertTrue(Files.isRegularFile(root.resolve("objects").resolve(a.rutaInterna())));
  }

  @Test
  void aliasJpegYExtensionMayuscula() throws Exception {
    assertEquals(
        "image/jpeg",
        servicio
            .subir(null, "rio.JPEG", "image/jpeg", 1L, new ByteArrayInputStream(bytes("jpg")))
            .tipoMime());
  }

  @Test
  void rechazaVacio() {
    assertThrows(
        ArchivoException.class,
        () ->
            servicio.subir(
                null, "vacio.png", "image/png", 1L, new ByteArrayInputStream(new byte[0])));
  }

  @Test
  void limitePorImagen() throws Exception {
    byte[] b = bytes("png");
    var s = service(almacen, 1, 100000);
    var e =
        assertThrows(
            ArchivoException.class,
            () -> s.subir(null, "rio.png", "image/png", 1L, new ByteArrayInputStream(b)));
    assertEquals(ArchivoException.Motivo.TAMANO, e.motivo());
  }

  @Test
  void limiteDuranteStreaming() throws Exception {
    var s = service(almacen, 10, 10);
    assertThrows(
        ArchivoException.class,
        () -> s.subir(null, "rio.mp4", "video/mp4", 1L, new ByteArrayInputStream(bytes("mp4"))));
    assertEquals(0, Files.list(root.resolve("staging")).count());
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "../rio.png",
        "..\\rio.png",
        "C:\\rio.png",
        "/etc/rio.png",
        "foto\r\n.png",
        "a<script>.png"
      })
  void evitaTraversalYNombresMaliciosos(String nombre) throws Exception {
    assertThrows(
        ArchivoException.class,
        () ->
            servicio.subir(null, nombre, "image/png", 1L, new ByteArrayInputStream(bytes("png"))));
  }

  @ParameterizedTest
  @ValueSource(strings = {"<html>hola</html>", "<svg></svg>", "MZejecutable"})
  void formatosActivosNoPermitidos(String contenido) {
    assertThrows(
        ArchivoException.class,
        () ->
            servicio.subir(
                null, "rio.png", "image/png", 1L, new ByteArrayInputStream(contenido.getBytes())));
  }

  @Test
  void noConfiaEnExtensionNiMime() throws Exception {
    assertThrows(
        ArchivoException.class,
        () ->
            servicio.subir(
                null, "rio.jpg", "image/png", 1L, new ByteArrayInputStream(bytes("png"))));
    assertThrows(
        ArchivoException.class,
        () ->
            servicio.subir(
                null, "rio.png", "image/jpeg", 1L, new ByteArrayInputStream(bytes("png"))));
  }

  @Test
  void firmaTruncadaNoEsImagen() throws Exception {
    assertThrows(
        ArchivoException.class,
        () ->
            servicio.subir(
                null,
                "rio.png",
                "image/png",
                1L,
                new ByteArrayInputStream(Arrays.copyOf(bytes("png"), 16))));
  }

  @Test
  void videoTruncadoRechazado() throws Exception {
    assertThrows(
        ArchivoException.class,
        () ->
            servicio.subir(
                null,
                "rio.mp4",
                "video/mp4",
                1L,
                new ByteArrayInputStream(Arrays.copyOf(bytes("mp4"), 32))));
  }

  @Test
  void idempotenciaYNoSobrescritura() throws Exception {
    var id = UUID.randomUUID();
    var a = servicio.subir(id, "rio.png", "image/png", 1L, new ByteArrayInputStream(bytes("png")));
    assertEquals(
        a, servicio.subir(id, "rio.png", "image/png", 1L, new ByteArrayInputStream(bytes("png"))));
    assertThrows(
        ArchivoException.class,
        () ->
            servicio.subir(
                id, "otro.png", "image/png", 1L, new ByteArrayInputStream(bytes("png"))));
  }

  @Test
  void eliminarEsIdempotenteYCancelaCargaTardia() throws Exception {
    var id = UUID.randomUUID();
    servicio.subir(id, "rio.png", "image/png", 1L, new ByteArrayInputStream(bytes("png")));
    servicio.eliminar(id);
    servicio.eliminar(id);
    assertThrows(ArchivoException.class, () -> servicio.metadata(id));
    assertThrows(
        ArchivoException.class,
        () ->
            servicio.subir(id, "rio.png", "image/png", 1L, new ByteArrayInputStream(bytes("png"))));
  }

  @Test
  void borrarAntesDeUploadImpideReaparicion() throws Exception {
    var id = UUID.randomUUID();
    servicio.eliminar(id);
    assertThrows(
        ArchivoException.class,
        () ->
            servicio.subir(id, "rio.png", "image/png", 1L, new ByteArrayInputStream(bytes("png"))));
  }

  @Test
  void reinicioConservaBytesYMetadata() throws Exception {
    var a =
        servicio.subir(null, "rio.webp", "image/webp", 1L, new ByteArrayInputStream(bytes("webp")));
    var otro = service(new AlmacenLocal(root, new MetadatosJson()), 10_000_000, 100_000_000);
    assertEquals(a, otro.metadata(a.id()));
    assertArrayEquals(bytes("webp"), otro.abrir(a.id()).readAllBytes());
  }

  @Test
  void metadataFallidaNoPublicaBinarioNiDejaTemporal() throws Exception {
    var meta =
        new MetadatosJson() {
          public void guardar(Path p, Archivo a) throws IOException {
            throw new IOException("Fallo simulado");
          }
        };
    var s = service(new AlmacenLocal(root, meta), 10_000_000, 100_000_000);
    assertThrows(
        ArchivoException.class,
        () -> s.subir(null, "rio.png", "image/png", 1L, new ByteArrayInputStream(bytes("png"))));
    assertEquals(0, Files.list(root.resolve("objects")).count());
    assertEquals(0, Files.list(root.resolve("staging")).count());
  }

  @Test
  void recuperaStagingAbandonado() throws Exception {
    Files.createDirectories(root.resolve("staging/incompleto"));
    Files.writeString(root.resolve("staging/incompleto/content"), "parcial");
    new AlmacenLocal(root, new MetadatosJson());
    assertFalse(Files.exists(root.resolve("staging/incompleto")));
  }

  @Test
  void archivoInexistente() {
    assertThrows(ArchivoException.class, () -> servicio.metadata(UUID.randomUUID()));
  }
}
