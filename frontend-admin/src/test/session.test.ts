import { beforeEach, afterEach, describe, it, expect, vi } from "vitest";

const key = "aquacontrol.admin.session";
beforeEach(() => { sessionStorage.clear(); vi.resetModules(); });
afterEach(() => { vi.restoreAllMocks(); sessionStorage.clear(); });

describe("Sesión al volver a cargar el módulo", () => {
  it("recupera el token y su vencimiento absoluto en la misma pestaña", async () => {
    const first = (await import("../services/session")).session;
    const deadline = Date.now() + 60000;
    first.set("jwt-persistido", deadline);
    expect(JSON.parse(sessionStorage.getItem(key)!)).toEqual({ accessToken: "jwt-persistido", expiresAt: deadline });
    vi.resetModules();
    const reloaded = (await import("../services/session")).session;
    expect(reloaded.get()).toBe("jwt-persistido");
    expect(reloaded.expiresAt()).toBe(deadline);
  });
  it.each([
    "{JSON inválido",
    JSON.stringify({ accessToken: "vencido", expiresAt: 1 }),
    JSON.stringify({ accessToken: "sin-fecha" }),
  ])("descarta una sesión inválida o vencida: %s", async (value) => {
    sessionStorage.setItem(key, value);
    const { session } = await import("../services/session");
    expect(session.get()).toBeNull();
    expect(sessionStorage.getItem(key)).toBeNull();
  });
  it("permite sesión en memoria si el navegador bloquea almacenamiento", async () => {
    vi.spyOn(Storage.prototype, "getItem").mockImplementation(() => { throw new DOMException("Bloqueado", "SecurityError"); });
    vi.spyOn(Storage.prototype, "setItem").mockImplementation(() => { throw new DOMException("Bloqueado", "SecurityError"); });
    const { session } = await import("../services/session");
    expect(() => session.set("jwt-en-memoria", Date.now() + 60000)).not.toThrow();
    expect(session.get()).toBe("jwt-en-memoria");
    session.expire();
    expect(session.get()).toBeNull();
  });
});
