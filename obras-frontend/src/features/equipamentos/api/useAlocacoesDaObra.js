import { useCallback, useEffect, useState } from "react";
import { mensagemErro, requisicaoCancelada } from "../../../shared/api/http.js";
import {
  listarAlocacoesDaObra,
  listarEquipeDaObra,
} from "./equipamentosApi.js";

const INICIAL = { alocacoes: null, equipe: [], carregando: true, erro: null };

/**
 * Alocações ativas da obra e a equipe (para mostrar o nome do responsável). A equipe é opcional:
 * se o usuário não puder vê-la, a tela mostra "Usuário #id" no lugar do nome.
 */
export function useAlocacoesDaObra(obraId) {
  const [estado, setEstado] = useState(INICIAL);
  const [tentativa, setTentativa] = useState(0);

  const recarregar = useCallback(() => setTentativa((n) => n + 1), []);

  useEffect(() => {
    const controle = new AbortController();
    setEstado((atual) => ({ ...atual, carregando: true, erro: null }));
    Promise.all([
      listarAlocacoesDaObra(obraId, controle.signal),
      listarEquipeDaObra(obraId, controle.signal).catch((err) => {
        if (requisicaoCancelada(err)) throw err;
        return [];
      }),
    ])
      .then(([alocacoes, equipe]) =>
        setEstado({ alocacoes, equipe, carregando: false, erro: null }),
      )
      .catch((err) => {
        if (requisicaoCancelada(err)) return;
        setEstado({
          alocacoes: null,
          equipe: [],
          carregando: false,
          erro: mensagemErro(err),
        });
      });
    return () => controle.abort();
  }, [obraId, tentativa]);

  return { ...estado, recarregar };
}
