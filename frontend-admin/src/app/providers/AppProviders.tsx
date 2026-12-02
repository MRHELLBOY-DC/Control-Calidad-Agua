import type { ReactNode } from "react";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { AuthProvider } from "../../features/auth/components/AuthProvider";
import { ToastProvider } from "../../components/shared/feedback";
const client = new QueryClient({
  defaultOptions: {
    queries: { staleTime: 20000, retry: false, refetchOnWindowFocus: false },
    mutations: { retry: false },
  },
});
export function AppProviders({ children }: { children: ReactNode }) {
  return (
    <QueryClientProvider client={client}>
      <ToastProvider>
        <AuthProvider>{children}</AuthProvider>
      </ToastProvider>
    </QueryClientProvider>
  );
}
