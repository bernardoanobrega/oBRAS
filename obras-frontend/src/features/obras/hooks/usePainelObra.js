import { useCallback, useEffect, useState } from 'react';
import { buscarPainelObra } from '../api/painelApi.js';
import { adaptarPainel } from '../adapters/adaptarPainel.js';

const CARREGANDO = { painel: null, carregando: true, erro: null };

/**
 * Painel agregado da obra (GET /painel). Mesmo padrão do useDiario: a busca roda no
 * useEffect com a guarda `vivo`, então a resposta atrasada de uma obra que a pessoa
 * já deixou (ou de um recarregar anterior) é descartada e não sobrescreve a tela.
 */
export function usePainelObra(obraId) {
  const [estado, setEstado] = useState(CARREGANDO);
  const [tentativa, setTentativa] = useState(0);

  const recarregar = useCallback(() => setTentativa((n) => n + 1), []);

  useEffect(() => {
    const id = Number(obraId);
    if (!obraId || !Number.isInteger(id) || id <= 0) {
      setEstado({ painel: null, carregando: false, erro: { mensagem: 'Obra inválida.' } });
      return undefined;
    }

    let vivo = true;
    setEstado(CARREGANDO);
    buscarPainelObra(id)
      .then((dto) => {
        if (vivo) setEstado({ painel: adaptarPainel(dto), carregando: false, erro: null });
      })
      .catch((falha) => {
        if (vivo) setEstado({ painel: null, carregando: false, erro: falha });
      });

    return () => {
      vivo = false;
    };
  }, [obraId, tentativa]);

  return { ...estado, recarregar };
}
