// Persistencia por pestaña. No almacenar contraseñas ni perfiles/roles del usuario.
const STORAGE_KEY = "aquacontrol.admin.session";
interface StoredSession {
  accessToken: string;
  expiresAt: number;
}
function readStored(): StoredSession | null {
  try {
    const raw = window.sessionStorage.getItem(STORAGE_KEY);
    if (!raw) return null;
    const value: unknown = JSON.parse(raw);
    if (
      typeof value === "object" && value !== null &&
      "accessToken" in value && typeof value.accessToken === "string" && value.accessToken.length > 0 &&
      "expiresAt" in value && typeof value.expiresAt === "number" &&
      Number.isFinite(value.expiresAt) && value.expiresAt > Date.now()
    ) return { accessToken: value.accessToken, expiresAt: value.expiresAt };
    window.sessionStorage.removeItem(STORAGE_KEY);
  } catch {
    // Navegadores que bloquean almacenamiento mantienen solo la sesión en memoria.
    try { window.sessionStorage.removeItem(STORAGE_KEY); } catch { /* bloqueado */ }
  }
  return null;
}
const stored = readStored();
let token: string | null = stored?.accessToken ?? null;
let expiresAt: number | null = stored?.expiresAt ?? null;
let generation = 0;
const expired = new Set<() => void>();
export const session = {
  get: () => token,
  expiresAt: () => expiresAt,
  generation: () => generation,
  set: (value: string | null, deadline?: number) => {
    token = value;
    expiresAt = value && deadline && Number.isFinite(deadline) ? deadline : null;
    generation++;
    try {
      if (token && expiresAt && expiresAt > Date.now())
        window.sessionStorage.setItem(STORAGE_KEY, JSON.stringify({ accessToken: token, expiresAt }));
      else window.sessionStorage.removeItem(STORAGE_KEY);
    } catch { /* Sesión en memoria si el navegador no permite persistir. */ }
  },
  expire: () => {
    session.set(null);
    expired.forEach((fn) => fn());
  },
  subscribe: (fn: () => void) => {
    expired.add(fn);
    return () => {
      expired.delete(fn);
    };
  },
};
