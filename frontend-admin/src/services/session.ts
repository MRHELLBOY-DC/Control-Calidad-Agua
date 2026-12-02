// JWT solo en memoria: recargar exige login. No hay persistencia de credenciales.
let token: string | null = null;
let generation = 0;
const expired = new Set<() => void>();
export const session = {
  get: () => token,
  generation: () => generation,
  set: (value: string | null) => {
    token = value;
    generation++;
  },
  expire: () => {
    token = null;
    generation++;
    expired.forEach((fn) => fn());
  },
  subscribe: (fn: () => void) => {
    expired.add(fn);
    return () => {
      expired.delete(fn);
    };
  },
};
