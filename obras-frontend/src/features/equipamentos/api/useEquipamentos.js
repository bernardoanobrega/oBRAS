import { useCallback, useEffect, useState } from "react";
import { mensagemErro, requisicaoCancelada } from "../../../shared/api/http.js";
import { listarEquipamentos } from "./equipamentosApi.js";

/** Página do catálogo com filtros. `resultado` é null até a primeira resposta. */
export function useEquipamentos({ status, tipo, busca, page, size }) {
  const [estado, setEstado] = useState({
    resultado: null,
    carregando: true,
    erro: null,
  });
  const [tentativa, setTentativa] = useState(0);

  const recarregar = useCallback(() => setTentativa((n) => n + 1), []);

  useEffect(() => {
    const controle = new AbortController();
    setEstado((atual) => ({ ...atual, carregando: true, erro: null }));
    listarEquipamentos({ status, tipo, busca, page, size }, controle.signal)
      .then((resultado) =>
        setEstado({ resultado, carregando: false, erro: null }),
      )
      .catch((err) => {
        if (requisicaoCancelada(err)) return;
        setEstado({
          resultado: null,
          carregando: false,
          erro: mensagemErro(err),
        });
      });
    return () => controle.abort();
  }, [status, tipo, busca, page, size, tentativa]);

  return { ...estado, recarregar };
}
