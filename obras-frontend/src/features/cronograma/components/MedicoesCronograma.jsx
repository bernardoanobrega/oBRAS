import { useCallback, useEffect, useState } from 'react';
import Badge from '../../../shared/components/ui/Badge.jsx';
import Button from '../../../shared/components/ui/Button.jsx';
import Spinner from '../../../shared/components/ui/Spinner.jsx';
import { mensagemErro, requisicaoCancelada } from '../../../shared/api/http.js';
import { useConfirmar } from '../../../shared/components/feedback/Confirmacao.jsx';
import { formatarDataIso } from '../../../shared/utils/formatadores.js';
import { aprovarMedicao, listarMedicoes } from '../api/cronogramaApi.js';
import {
  contarPendentes,
  filtrarMedicoes,
  FILTROS_MEDICAO,
  formatarQuantidade,
  statusMedicao,
} from '../utils/cronograma.js';
import RejeitarMedicaoModal from './RejeitarMedicaoModal.jsx';

function ItemMedicao({ medicao, podeAvaliar, avaliando, onAprovar, onRejeitar }) {
  const status = statusMedicao(medicao.status);
  const pendente = medicao.status === 'AGUARDANDO_VALIDACAO';
  return (
    <li className="flex flex-col gap-3 px-5 py-4 md:flex-row md:items-start">
      <div className="min-w-0 flex-1 space-y-1">
        <div className="flex flex-wrap items-center gap-2">
          <p className="font-medium text-texto">{medicao.descricaoServico}</p>
          <Badge tom={status.tom}>{status.rotulo}</Badge>
        </div>
        <p className="text-sm text-texto">
          {formatarQuantidade(medicao.quantidadeExecutada, medicao.unidade)}
        </p>
        <p className="text-xs text-texto-fraco">
          {medicao.faseCodigo} — {medicao.faseNome} · aferida em{' '}
          {formatarDataIso(medicao.dataAfericao)}
          {medicao.dataAvaliacao && ` · avaliada em ${formatarDataIso(medicao.dataAvaliacao)}`}
        </p>
        {medicao.observacao && <p className="text-sm text-texto-suave">{medicao.observacao}</p>}
        {medicao.motivoRejeicao && (
          <p className="rounded-lg border border-perigo/40 bg-perigo-fundo px-3 py-2 text-sm text-perigo">
            Motivo da rejeição: {medicao.motivoRejeicao}
          </p>
        )}
      </div>
      {pendente && podeAvaliar && (
        <div className="flex shrink-0 gap-2">
          <Button variante="secundario" onClick={() => onRejeitar(medicao)} disabled={avaliando}>
            Rejeitar
          </Button>
          <Button onClick={() => onAprovar(medicao)} disabled={avaliando}>
            Aprovar
          </Button>
        </div>
      )}
    </li>
  );
}

/**
 * UC08 e UC09: medições da obra. O Mestre de Obras registra; o Gestor da Obra aprova ou rejeita as
 * pendentes. versao muda quando o painel registra uma medição nova, para recarregar a lista.
 */
export default function MedicoesCronograma({
  obraId,
  versao,
  podeRegistrar,
  podeAvaliar,
  onRegistrar,
}) {
  const [medicoes, setMedicoes] = useState(null);
  const [erro, setErro] = useState(null);
  const [filtro, setFiltro] = useState('TODAS');
  const [avaliando, setAvaliando] = useState(false);
  const [rejeitando, setRejeitando] = useState(null);
  const confirmar = useConfirmar();

  const carregar = useCallback(
    async (signal) => {
      setErro(null);
      try {
        setMedicoes(await listarMedicoes(obraId, signal));
      } catch (e) {
        if (!requisicaoCancelada(e)) setErro(mensagemErro(e));
      }
    },
    [obraId],
  );

  useEffect(() => {
    const controle = new AbortController();
    carregar(controle.signal);
    return () => controle.abort();
  }, [carregar, versao]);

  async function aprovar(medicao) {
    const ok = await confirmar({
      titulo: 'Aprovar medição?',
      mensagem: `A medição "${medicao.descricaoServico}" será aprovada.`,
      textoConfirmar: 'Aprovar medição',
    });
    if (!ok) return;
    setAvaliando(true);
    try {
      await aprovarMedicao(obraId, medicao.id);
      await carregar();
    } catch (e) {
      setErro(mensagemErro(e));
    } finally {
      setAvaliando(false);
    }
  }

  const pendentes = contarPendentes(medicoes ?? []);
  const visiveis = filtrarMedicoes(medicoes ?? [], filtro);

  return (
    <section
      aria-label="Medições"
      className="rounded-xl border border-borda bg-superficie shadow-sm"
    >
      <header className="flex flex-wrap items-center gap-3 px-5 py-4">
        <h2 className="text-lg font-semibold text-texto">Medições</h2>
        {pendentes > 0 && <Badge tom="amarelo">{pendentes} aguardando validação</Badge>}
        {podeRegistrar && (
          <Button className="ml-auto" onClick={() => onRegistrar(null)}>
            Registrar medição
          </Button>
        )}
      </header>

      <div role="group" aria-label="Filtrar medições" className="flex flex-wrap gap-2 px-5 pb-3">
        {Object.entries(FILTROS_MEDICAO).map(([valor, rotulo]) => (
          <button
            key={valor}
            type="button"
            aria-pressed={filtro === valor}
            onClick={() => setFiltro(valor)}
            className={`min-h-[44px] rounded-full border px-4 text-sm md:min-h-[32px] ${
              filtro === valor
                ? 'border-brand bg-brand-fundo text-brand'
                : 'border-borda text-texto-suave hover:bg-superficie-alta'
            }`}
          >
            {rotulo}
          </button>
        ))}
      </div>

      {erro && (
        <p role="alert" className="mx-5 mb-4 rounded-lg bg-perigo-fundo p-3 text-sm text-perigo">
          {erro}
        </p>
      )}
      {!erro && !medicoes && <Spinner className="py-6" />}
      {medicoes && visiveis.length === 0 && (
        <p className="border-t border-borda px-5 py-6 text-sm text-texto-suave">
          {medicoes.length === 0
            ? 'Nenhuma medição registrada nesta obra.'
            : 'Nenhuma medição neste filtro.'}
        </p>
      )}
      {visiveis.length > 0 && (
        <ul className="divide-y divide-borda border-t border-borda">
          {visiveis.map((medicao) => (
            <ItemMedicao
              key={medicao.id}
              medicao={medicao}
              podeAvaliar={podeAvaliar}
              avaliando={avaliando}
              onAprovar={aprovar}
              onRejeitar={setRejeitando}
            />
          ))}
        </ul>
      )}

      <RejeitarMedicaoModal
        obraId={obraId}
        medicao={rejeitando}
        onFechar={() => setRejeitando(null)}
        onRejeitada={() => {
          setRejeitando(null);
          carregar();
        }}
      />
    </section>
  );
}
