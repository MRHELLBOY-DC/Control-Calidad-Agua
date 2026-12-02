export type Rol = "ADMINISTRADOR" | "TECNICO";
export type EstadoUsuario = "ACTIVO" | "INACTIVO";
export interface Usuario {
  id: number;
  nombre: string;
  apellido: string;
  email: string;
  rol: Rol;
  estado: EstadoUsuario;
  creadoEn: string;
  actualizadoEn: string;
}
export interface Sesion {
  accessToken: string;
  tokenType: string;
  expiresIn: number;
  user: Pick<Usuario, "id" | "nombre" | "email" | "rol">;
}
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
  departamentoId?: number;
  municipioId?: number;
}
export type TipoAgua = "RIO" | "ARROYO" | "LAGO" | "HUMEDAL";
export interface Archivo {
  id: number;
  archivoExternoId: string;
  nombreOriginal: string;
  tipoMime: string;
  tamano: number;
  registradoEn: string;
  gestionado?: boolean;
}
export interface CuerpoAgua {
  id: number;
  nombre: string;
  descripcion: string;
  tipo: TipoAgua;
  latitud: number;
  longitud: number;
  comunidadId: number;
  archivos?: Archivo[];
  creadoEn?: string;
  actualizadoEn?: string;
}
export type EstadoSalida =
  "PROGRAMADA" | "EN_PROGRESO" | "FINALIZADA" | "CANCELADA";
export interface Persona {
  id: number;
  nombre: string;
  apellido: string;
  estado: EstadoUsuario;
}
export interface Salida {
  id: number;
  descripcion: string;
  fechaInicio: string;
  fechaFin: string;
  estado: EstadoSalida;
  administrador: Persona;
  tecnicos: Persona[];
  cuerposAgua: CuerpoAgua[];
  muestreosRegistrados: number;
  creadoEn: string;
  actualizadoEn: string;
}
export type EstadoMuestreo =
  "BORRADOR" | "PENDIENTE_REVISION" | "OBSERVADO" | "APROBADO" | "PUBLICADO";
export type Clasificacion =
  "MUY_CLARA" | "CLARA" | "LIGERAMENTE_TURBIA" | "TURBIA" | "MUY_TURBIA";
export interface Turbidez {
  ntu: number;
  clasificacion: Clasificacion;
}
export interface Caudal {
  ancho: number;
  profundidadMedia: number;
  velocidadMedia: number;
  areaTransversal: number;
  caudal: number;
}
export interface Revision {
  id: number;
  responsableId: number;
  estadoAnterior: EstadoMuestreo;
  estadoNuevo: EstadoMuestreo;
  motivo: string | null;
  fecha: string;
}
export interface Muestreo {
  id: number;
  salidaCampoId: number;
  cuerpoAguaId: number;
  tecnicoId: number;
  fechaMuestreo: string;
  observaciones: string | null;
  estado: EstadoMuestreo;
  turbidez: Turbidez | null;
  caudal: Caudal | null;
  archivos: Archivo[];
  historial: Revision[];
  creadoEn: string;
  actualizadoEn: string;
}
export interface AccionPublicacion {
  id: number;
  publicacionId: number;
  administradorId: number;
  accion: "PUBLICAR" | "EDITAR" | "RETIRAR" | "REPUBLICAR";
  fecha: string;
  estado: "PUBLICADA" | "RETIRADA";
  titulo: string;
  articulo: string | null;
}
export interface Publicacion {
  id: number;
  muestreoId: number;
  cuerpoAguaId: number;
  titulo: string;
  articulo: string | null;
  administradorId: number;
  publicadoEn: string;
  actualizadoEn: string;
  estado: "PUBLICADA" | "RETIRADA";
  historial: AccionPublicacion[];
}
export interface PendientePublicacion {
  id: number;
  cuerpoAguaId: number;
  cuerpoAgua: string;
  fechaMuestreo: string;
  ntu: number;
  clasificacion: Clasificacion;
  caudal: number;
}
export interface ProximaSalida {
  id: number;
  descripcion: string;
  fechaInicio: string;
  fechaFin: string;
  estado: EstadoSalida;
}
export interface DashboardAdmin {
  departamentos: number;
  municipios: number;
  comunidades: number;
  cuerposAgua: number;
  tecnicosActivos: number;
  salidasProgramadas: number;
  salidasEnProgreso: number;
  salidasFinalizadas: number;
  muestreosPendientesRevision: number;
  muestreosAprobados: number;
  muestreosPublicados: number;
  distribucionCuerpos: Record<string, number>;
  ultimosMuestreos: {
    id: number;
    cuerpoAguaId: number;
    cuerpoAgua: string;
    tecnicoId: number;
    fechaMuestreo: string;
    estado: EstadoMuestreo;
  }[];
  proximasSalidas: ProximaSalida[];
}
export interface DashboardTecnico {
  salidasAsignadas: number;
  salidasEnProgreso: number;
  muestreosRegistrados: number;
  borradores: number;
  pendientesRevision: number;
  observados: number;
  aprobados: number;
  publicados: number;
  proximasSalidas: ProximaSalida[];
}
export interface Indicadores {
  cuerposAgua: number;
  salidasCampo: number;
  muestreos: number;
  analisisCompletos: number;
  aprobados: number;
  publicados: number;
  promedioTurbidez: number | null;
  promedioCaudal: number | null;
  ultimoMuestreo: string | null;
  distribucionTurbidez: Record<string, number>;
  [key: string]: number | string | null | Record<string, number>;
}
export interface ReporteTerritorial {
  id: number;
  departamento: string;
  municipio: string;
  comunidad: string;
  cuerpoAgua: string | null;
  indicadores: Indicadores;
}
export interface ReporteMedicion {
  muestreoId: number;
  cuerpoAguaId: number;
  cuerpoAgua: string;
  comunidad: string;
  tecnico: string;
  fechaMuestreo: string;
  estado: EstadoMuestreo;
  ntu: number | null;
  clasificacion: Clasificacion | null;
  caudal: number | null;
  publicacionVigente: boolean;
}
export type Filtros = Record<string, string | number | undefined>;
