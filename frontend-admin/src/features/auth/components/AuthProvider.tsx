import {
  createContext,
  useContext,
  useState,
  useEffect,
  useRef,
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
}
const AuthContext = createContext<Auth | null>(null);
export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<Usuario | null>(null);
  const [expired, setExpired] = useState(false);
  const client = useQueryClient();
  const timer = useRef<ReturnType<typeof setTimeout> | undefined>(undefined);
  const logout = () => {
    clearTimeout(timer.current);
    session.set(null);
    void client.cancelQueries();
    client.clear();
    setUser(null);
  };
  useEffect(
    () =>
      session.subscribe(() => {
        clearTimeout(timer.current);
        void client.cancelQueries();
        client.clear();
        setUser(null);
        setExpired(true);
      }),
    [client],
  );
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
    session.set(data.accessToken);
    try {
      const me = await get<Usuario>("/auth/me");
      if (me.estado !== "ACTIVO") throw new Error("El usuario está inactivo");
      setUser(me);
      setExpired(false);
      clearTimeout(timer.current);
      timer.current = setTimeout(() => session.expire(), data.expiresIn * 1000);
    } catch (e) {
      session.set(null);
      throw e;
    }
  }
  return (
    <AuthContext.Provider value={{ user, login, logout, expired }}>
      {children}
    </AuthContext.Provider>
  );
}
export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error("Falta AuthProvider");
  return ctx;
}
