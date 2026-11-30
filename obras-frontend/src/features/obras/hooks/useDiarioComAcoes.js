import { useCallback, useMemo } from 'react';
import {
  criarDiario,
  criarOcorrencia,
  criarOcorrenciaRapida,
  editarDiario,
  editarOcorrencia,
  excluirDiario,
  excluirFoto,
  excluirOcorrencia,
} from '../api/diarioApi.js';
import { useDiario } from '../api/useDiario.js';
import { normalizarDiarioDto } from '../adapters/diarioFormulario.js';
import { payloadAlterarDiario, payloadNovoDiario } from '../adapters/validarDiario.js';

/** Mensagem do 409 (ADR-23): outra pessoa salvou o mesmo registro depois que esta tela o leu. */
export const MENSAGEM_CONFLITO =
  'Outra pessoa alterou este registro enquanto você editava. Os dados foram recarregados: feche e abra de novo para editar.';

/**
 * Lock otimista (ADR-23): a edição reenvia a versão lida. Se o backend responder 409,
 * recarrega o diário (para a tela mostrar a versão atual) e repassa o erro com uma
 * mensagem que diz o que fazer; o modal a exibe com mensagemErro(e).
 */
async function comConflitoRecarregando(acao, recarregar) {
  try {
    return await acao();
  } catch (e) {
    if (e?.response?.status === 409) {
      recarregar();
      e.response = { ...e.response, data: { ...(e.response.data ?? {}), mensagem: MENSAGEM_CONFLITO } };
    }
    throw e;
  }
}

/** Diário selecionado (useDiario) mais as ações de criar, editar e excluir diário, ocorrência e foto. */
export function useDiarioComAcoes(obraId) {
  const dados = useDiario(obraId);
  const diario = useMemo(() => normalizarDiarioDto(dados.diario), [dados.diario]);

  /**
   * alvo = o diário que o MODAL está editando (null = "Novo diário").
   * Não usar o diário selecionado na lista: com um diário selecionado, "Novo diário" editava o selecionado
   * (bug da auditoria L37), e o "Editar" de um card podia editar outro diário.
   */
  const salvarDiario = useCallback(
    async (formulario, alvo = null) => {
      const salvo = alvo?.id
        ? await comConflitoRecarregando(
            () => editarDiario(obraId, alvo.id, { ...payloadAlterarDiario(formulario), versao: alvo.versao }),
            dados.recarregar,
          )
        : await criarDiario(obraId, payloadNovoDiario(formulario));
      dados.recarregar();
      return salvo;
    },
    [obraId, dados],
  );

  // recebe o diário aberto no modal: o selecionado na lista pode ser outro (mesmo cuidado do salvarDiario)
  const removerDiario = useCallback(
    async (alvo) => {
      if (!alvo?.id) return;
      await excluirDiario(obraId, alvo.id);
      dados.recarregar();
    },
    [obraId, dados],
  );

  const salvarOcorrencia = useCallback(
    async (payload, ocorrencia) => {
      if (!diario?.id) throw new Error('Selecione um diário para registrar a ocorrência.');
      const salva = ocorrencia?.id
        ? await comConflitoRecarregando(
            () => editarOcorrencia(obraId, ocorrencia.id, { ...payload, versao: ocorrencia.versao }),
            dados.recarregar,
          )
        : await criarOcorrencia(obraId, diario.id, payload);
      dados.recarregar();
      return salva;
    },
    [obraId, diario?.id, dados],
  );

  const removerOcorrencia = useCallback(
    async (ocorrencia) => {
      if (!ocorrencia?.id) return;
      await excluirOcorrencia(obraId, ocorrencia.id);
      dados.recarregar();
    },
    [obraId, dados],
  );

  const salvarOcorrenciaRapida = useCallback(
    async (payload) => {
      const salva = await criarOcorrenciaRapida(obraId, payload);
      dados.recarregar();
      return salva;
    },
    [obraId, dados],
  );

  const removerFoto = useCallback(
    async (foto) => {
      if (!foto?.id) return;
      await excluirFoto(obraId, foto.id);
      dados.recarregar();
    },
    [obraId, dados],
  );

  return {
    ...dados,
    diario,
    salvarDiario,
    removerDiario,
    salvarOcorrencia,
    removerOcorrencia,
    removerFoto,
    salvarOcorrenciaRapida,
  };
}
