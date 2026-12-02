export type Clasificacion =
  | "MUY_CLARA"
  | "CLARA"
  | "LIGERAMENTE_TURBIA"
  | "TURBIA"
  | "MUY_TURBIA"
  | "SIN_MUESTREOS";
export type TipoAgua = "RIO" | "ARROYO" | "LAGO" | "HUMEDAL";
export interface Pagina<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}
export interface Localidad {
  id: number;
  nombre: string;
  padreId: number | null;
}
export interface Archivo {
  id: number;
  nombreOriginal: string;
  tipoMime: string;
  tamano: number;
  contenidoUrl: string;
}
export interface CuerpoAgua {
  id: number;
  nombre: string;
  tipo: TipoAgua;
  descripcion: string;
  departamento: Localidad;
  municipio: Localidad;
  comunidad: Localidad;
  latitud: number;
  longitud: number;
  imagenPrincipal: Archivo | null;
  estado: Clasificacion;
  fechaUltimoMuestreo: string | null;
  ultimaPublicacionId: number | null;
}
export interface Turbidez {
  ntu: number;
  clasificacion: Exclude<Clasificacion, "SIN_MUESTREOS">;
}
export interface Caudal {
  ancho: number;
  profundidadMedia: number;
  velocidadMedia: number;
  areaTransversal: number;
  caudal: number;
}
export interface Publicacion {
  id: number;
  muestreoId: number;
  cuerpoAguaId: number;
  titulo: string;
  articulo: string | null;
  formatoArticulo: "TEXTO_PLANO";
  publicadoEn: string;
  actualizadoEn: string;
  fechaMuestreo: string;
  turbidez: Turbidez;
  caudal: Caudal;
  archivos: Archivo[];
}
export interface Historico {
  publicacionId: number;
  titulo: string;
  fechaMuestreo: string;
  ntu: number;
  clasificacion: Turbidez["clasificacion"];
  caudal: number;
}
export interface DetalleCuerpo {
  cuerpo: CuerpoAgua;
  ultimoAnalisis: Publicacion | null;
  galeria: Archivo[];
  historial: Pagina<Historico>;
}
export interface Estadisticas {
  departamentos: number;
  municipios: number;
  comunidades: number;
  cuerposAgua: number;
  publicaciones: number;
  cuerposConMuestreos: number;
  distribucion: Record<Clasificacion, number>;
}
export type Parametros = Record<string, string | number | undefined>;
