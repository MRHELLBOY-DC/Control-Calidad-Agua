import { useState } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { Navigate } from "react-router-dom";
import {
  ArrowRight,
  Droplets,
  Eye,
  EyeOff,
  ShieldCheck,
  Waves,
  MapPin,
  Activity,
} from "lucide-react";
import { loginSchema, type LoginValues } from "../schemas/login";
import { useAuth } from "../components/AuthProvider";
import { Button } from "../../../components/ui/button";
import { Field } from "../../../components/shared/forms";
import { mensajeError } from "../../../services/api";
import { LoadingSpinner } from "../../../components/shared/feedback";
export default function LoginPage() {
  const { user, login, expired, loading } = useAuth();
  const [show, setShow] = useState(false);
  const [error, setError] = useState("");
  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<LoginValues>({ resolver: zodResolver(loginSchema) });
  if (loading) return <LoadingSpinner />;
  if (user)
    return (
      <Navigate
        to={user.rol === "ADMINISTRADOR" ? "/dashboard" : "/tecnico/dashboard"}
        replace
      />
    );
  return (
    <main className="login-page">
      <section className="login-visual">
        <div className="brand brand-light">
          <span className="brand-symbol">
            <Droplets size={27} />
          </span>
          <div>
            CALIDAD DEL AGUA<small>MONITOREO AMBIENTAL</small>
          </div>
        </div>
        <div className="login-story">
          <span className="pill-light">
            <span />
            Conocimiento que protege
          </span>
          <h1>
            Cada muestra
            <br />
            cuenta una historia.
            <br />
            <em>Cuidemos el agua.</em>
          </h1>
          <p>
            Una plataforma para conectar el trabajo de campo con decisiones
            informadas sobre nuestros cuerpos de agua.
          </p>
          <div className="login-features">
            <span>
              <MapPin size={18} />
              Territorio
            </span>
            <span>
              <Activity size={18} />
              Monitoreo
            </span>
            <span>
              <Waves size={18} />
              Información
            </span>
          </div>
        </div>
        <div className="water-art" aria-hidden="true">
          <svg viewBox="0 0 800 320" preserveAspectRatio="none">
            <path
              d="M0 120 Q200 0 400 140 T800 110 V320 H0Z"
              fill="#0284c7"
              opacity=".38"
            />
            <path
              d="M0 190 Q180 70 400 190 T800 150 V320 H0Z"
              fill="#0ea5e9"
              opacity=".35"
            />
            <path
              d="M0 240 Q240 160 460 240 T800 210 V320 H0Z"
              fill="#34d399"
              opacity=".24"
            />
          </svg>
        </div>
        <small className="login-copyright">
          Sistema de Control de Calidad de Agua · Proyecto universitario
        </small>
      </section>
      <section className="login-form-section">
        <div className="login-card">
          <div className="mobile-brand">
            <Droplets />
            Calidad del Agua
          </div>
          <span className="eyebrow">PORTAL ADMINISTRATIVO Y TÉCNICO</span>
          <h2>Te damos la bienvenida</h2>
          <p className="subtitle">
            Ingresa a tu espacio de monitoreo ambiental.
          </p>
          {expired && (
            <p className="notice" role="status">
              Tu sesión expiró. Inicia sesión nuevamente.
            </p>
          )}
          <form
            onSubmit={handleSubmit(async (v) => {
              setError("");
              try {
                await login(v.email, v.password);
              } catch (e) {
                setError(mensajeError(e));
              }
            })}
            noValidate
          >
            <Field label="Correo electrónico" error={errors.email?.message}>
              <input
                type="email"
                autoComplete="username"
                placeholder="tu.correo@institucion.bo"
                {...register("email")}
              />
            </Field>
            <Field label="Contraseña" error={errors.password?.message}>
              <span className="password-input">
                <input
                  type={show ? "text" : "password"}
                  autoComplete="current-password"
                  placeholder="Ingresa tu contraseña"
                  {...register("password")}
                />
                <button
                  type="button"
                  aria-label={
                    show ? "Ocultar contraseña" : "Mostrar contraseña"
                  }
                  onClick={() => setShow(!show)}
                >
                  {show ? <EyeOff size={19} /> : <Eye size={19} />}
                </button>
              </span>
            </Field>
            {error && (
              <p role="alert" className="inline-error">
                {error}
              </p>
            )}
            <Button
              type="submit"
              disabled={isSubmitting}
              className="login-submit"
            >
              {isSubmitting ? "Verificando credenciales…" : "Iniciar sesión"}
              <ArrowRight size={18} />
            </Button>
          </form>
          <p className="login-security">
            <ShieldCheck size={17} />
            Acceso exclusivo para personal autorizado
          </p>
          <div className="login-help">
            ¿Necesitas acceso?{" "}
            <span>Contacta al administrador del sistema.</span>
          </div>
        </div>
        <footer>Monitorear. Comprender. Preservar.</footer>
      </section>
    </main>
  );
}
