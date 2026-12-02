import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useToast } from "../components/shared/feedback";
import { mensajeError } from "../services/api";
export function useAction<T, V>(
  mutationFn: (v: V) => Promise<T>,
  success = "Cambios guardados correctamente",
  onSuccess?: (data: T) => void,
) {
  const client = useQueryClient();
  const toast = useToast();
  return useMutation({
    mutationFn,
    onSuccess: async (data) => {
      await client.invalidateQueries();
      toast(success);
      onSuccess?.(data);
    },
    onError: (e) => toast(mensajeError(e), true),
  });
}
