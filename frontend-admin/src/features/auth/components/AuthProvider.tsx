import {
  createContext,
  useContext,
  useState,
  useEffect,
  useRef,
  useCallback,
  type ReactNode,
} from "react";
import { useQueryClient } from "@tanstack/react-query";
import type { Sesion, Usuario } from "../../../types/api";
import { api, get } from "../../../services/api";
import { session } from "../../../services/session";
interface Auth {
  user: Usuario | null;
  login: (email: string, password: string) => Promise<void>;
  logout: () => void;
  expired: boolean;
  loading: boolean;
}
const AuthContext = createContext<Auth | null>(null);
export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<Usuario | null>(null);
  const [expired, setExpired] = useState(false);
  const [loading, setLoading] = useState(() => Boolean(session.get()));
  const client = useQueryClient();
  const timer = useRef<ReturnType<typeof setTimeout> | undefined>(undefined);
  const clearPrivateData = useCallback((isExpired: boolean) => {
    clearTimeout(timer.current);
    void client.cancelQueries();
    client.clear();
    setUser(null);
    setLoading(false);
    setExpired(isExpired);
  }, [client]);
  const logout = () => {
    session.set(null);
    clearPrivateData(false);
  };
  const scheduleExpiry = useCallback((deadline: number) => {
    clearTimeout(timer.current);
    timer.current = setTimeout(() => session.expire(), Math.max(0, deadline - Date.now()));
  }, []);
  useEffect(
    () =>
      session.subscribe(() => clearPrivateData(true)),
    [clearPrivateData],
  );
  useEffect(() => {
    const deadline = session.expiresAt();
    if (!session.get() || !deadline) return;
    const version = session.generation();
    const controller = new AbortController();
    void get<Usuario>("/auth/me", undefined, controller.signal)
      .then((me) => {
        if (controller.signal.aborted || session.generation() !== version) return;
        if (me.estado !== "ACTIVO" || deadline <= Date.now()) {
          session.expire();
          return;
        }
        setUser(me);
        setExpired(false);
        scheduleExpiry(deadline);
      })
      .catch(() => {
        if (!controller.signal.aborted && session.generation() === version)
          session.expire();
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false);
      });
    return () => controller.abort();
  }, [scheduleExpiry]);
  useEffect(
    () => () => {
      clearTimeout(timer.current);
    },
    [],
  );
  async function login(email: string, password: string) {
    const { data } = await api.post<Sesion>("/auth/login", { email, password });
    await client.cancelQueries();
    client.clear();
    const deadline = Date.now() + data.expiresIn * 1000;
    session.set(data.accessToken, deadline);
    const version = session.generation();
    try {
      const me = await get<Usuario>("/auth/me");
      if (session.generation() !== version) return;
      if (me.estado !== "ACTIVO") throw new Error("El usuario está inactivo");
      if (deadline <= Date.now()) throw new Error("La sesión expiró");
      setUser(me);
      setExpired(false);
      scheduleExpiry(deadline);
    } catch (e) {
      if (session.generation() === version) session.set(null);
      throw e;
    }
  }
  return (
    <AuthContext.Provider value={{ user, login, logout, expired, loading }}>
      {children}
    </AuthContext.Provider>
  );
}
export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error("Falta AuthProvider");
  return ctx;
}
