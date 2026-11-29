import { useCallback, useEffect, useState } from 'react';
import Modal from '../../../shared/components/ui/Modal.jsx';
import InputNumero from '../../../shared/components/ui/InputNumero.jsx';
import TextArea from '../../../shared/components/ui/TextArea.jsx';
import Spinner from '../../../shared/components/ui/Spinner.jsx';
import { mensagemErro, requisicaoCancelada } from '../../../shared/api/http.js';
import { useEnvioFormulario } from '../../../shared/hooks/useEnvioFormulario.js';
import { formatarDataIso } from '../../../shared/utils/formatadores.js';
import { listarAvancos, registrarAvanco } from '../api/cronogramaApi.js';
import {
  faseEncerrada,
  formatarPercentualInteiro,
  paraDecimal,
  situacao,
} from '../utils/cronograma.js';
import SituacaoBadge from './SituacaoBadge.jsx';
import RodapeFormulario from './RodapeFormulario.jsx';

/**
 * Avanço físico da fase: registra o percentual acumulado e mostra o histórico
 */
export default function AvancosFaseModal({ aberto, obraId, fase, podeRegistrar, onFechar, onAlterado }) {
  const [avancos, setAvancos] = useState(null);
  const [erroLista, setErroLista] = useState(null);
  const [percentual, setPercentual] = useState('');
  const [observacao, setObservacao] = useState('');
  const { erros, erroGeral, enviando, enviar, limpar } = useEnvioFormulario();
  const faseId = fase?.id;

  const carregar = useCallback(
    async (signal) => {
      setErroLista(null);
      try {
        setAvancos(await listarAvancos(obraId, faseId, signal));
      } catch (e) {
        if (!requisicaoCancelada(e)) setErroLista(mensagemErro(e));
      }
    },
    [obraId, faseId],
  );

  useEffect(() => {
    if (!aberto || faseId == null) return undefined;
    setAvancos(null);
    setPercentual('');
    setObservacao('');
    limpar();
    const controle = new AbortController();
    carregar(controle.signal);
    return () => controle.abort();
  }, [aberto, faseId, carregar, limpar]);

  async function aoEnviar(e) {
    e.preventDefault();
    const dto = {
      percentualAcumulado: paraDecimal(percentual),
      observacao: observacao.trim() || null,
    };
    const sucesso = await enviar(() => registrarAvanco(obraId, faseId, dto));
    if (sucesso) {
      setPercentual('');
      setObservacao('');
      carregar();
      onAlterado();
    }
  }

  const recentesPrimeiro = [...(avancos ?? [])].reverse();

  return (
    <Modal aberto={aberto} onFechar={onFechar} titulo="Avanço físico" largura="max-w-xl">
      {fase && (
        <div className="space-y-4">
          <div className="flex items-start justify-between gap-3">
            <div className="min-w-0">
              <p className="text-xs text-texto-suave">{fase.codigo}</p>
              <p className="font-medium text-texto">{fase.nome}</p>
              <div className="mt-1">
                <SituacaoBadge codigo={fase.situacao} />
              </div>
            </div>
            <p className="text-3xl font-semibold text-texto">
              {formatarPercentualInteiro(fase.percentualConcluido)}
            </p>
          </div>

          {podeRegistrar && (
            <form onSubmit={aoEnviar} className="space-y-3 rounded-lg bg-superficie-alta/60 p-3">
              <InputNumero
                label="Novo percentual acumulado (%)"
                name="percentualAcumulado"
                placeholder={`Atual: ${formatarPercentualInteiro(fase.percentualConcluido)}`}
                valor={percentual}
                onChange={setPercentual}
                erro={erros.percentualAcumulado}
                required
              />
              <TextArea
                label="Observação (opcional)"
                name="observacao"
                rows={2}
                value={observacao}
                onChange={(e) => setObservacao(e.target.value)}
                erro={erros.observacao}
                maxLength={500}
              />
              <RodapeFormulario
                erroGeral={erroGeral}
                enviando={enviando}
                onCancelar={onFechar}
                rotuloEnviar="Registrar avanço"
              />
            </form>
          )}

          {!podeRegistrar && faseEncerrada(fase) && (
            <p className="rounded-lg bg-superficie-alta p-3 text-sm text-texto-suave">
              Fase {situacao(fase.situacao).rotulo.toLowerCase()}: não é possível registrar novos
              avanços.
            </p>
          )}

          {podeRegistrar && fase.status === 'EM_ANDAMENTO' && fase.percentualConcluido >= 100 && (
            <p className="text-xs text-texto-suave">
              Avanço de 100% registrado. Conclua a fase pelo menu de ações da linha.
            </p>
          )}

          <section aria-label="Histórico de avanços">
            <h3 className="mb-1 text-sm font-semibold text-texto">Histórico de avanços</h3>
            {erroLista && <p className="text-sm text-perigo">{erroLista}</p>}
            {!erroLista && !avancos && <Spinner className="py-4" />}
            {avancos?.length === 0 && (
              <p className="py-2 text-sm text-texto-suave">Nenhum avanço registrado.</p>
            )}
            <ul>
              {recentesPrimeiro.map((avanco) => (
                <li
                  key={avanco.id}
                  className="flex items-start justify-between gap-3 border-t border-borda py-2 first:border-t-0"
                >
                  <div className="min-w-0">
                    <p className="text-xs text-texto-fraco">{formatarDataIso(avanco.dataRegistro)}</p>
                    {avanco.observacao && (
                      <p className="mt-0.5 text-sm text-texto-suave">{avanco.observacao}</p>
                    )}
                  </div>
                  <p className="text-sm font-semibold text-texto">
                    {formatarPercentualInteiro(avanco.percentualAcumulado)}
                  </p>
                </li>
              ))}
            </ul>
          </section>

          {!podeRegistrar && (
            <div className="flex justify-end">
              <button
                type="button"
                onClick={onFechar}
                className="min-h-[44px] rounded-lg border border-borda-forte px-4 text-sm text-texto hover:bg-superficie-alta md:min-h-[36px]"
              >
                Fechar
              </button>
            </div>
          )}
        </div>
      )}
    </Modal>
  );
}
