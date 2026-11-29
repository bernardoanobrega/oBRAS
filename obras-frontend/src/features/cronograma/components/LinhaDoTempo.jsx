import { Search } from 'lucide-react';
import EmptyState from '../../../shared/components/feedback/EmptyState.jsx';
import {
  diasDeDesvio,
  formatarDataCurta,
  formatarPercentualInteiro,
  limitarPercentual,
  LIMITE_LINHAS_INICIAL,
  pluralizar,
  posicaoNaLinhaDoTempo,
  situacao,
} from '../utils/cronograma.js';
import FaseAcoesMenu from './FaseAcoesMenu.jsx';

const COR_PONTO = {
  verde: 'bg-sucesso',
  vermelho: 'bg-perigo-forte',
  cinza: 'bg-neutro',
};

const COR_BARRA_PRAZO = {
  CONCLUIDA: 'bg-sucesso',
  EM_DIA: 'bg-sucesso',
  ATRASADA: 'bg-perigo-forte',
  NAO_INICIADA: 'bg-info',
  CANCELADA: 'bg-neutro',
};

const corBarraAvanco = (codigoSituacao) => {
  if (codigoSituacao === 'ATRASADA') return 'bg-perigo-forte';
  if (codigoSituacao === 'CANCELADA') return 'bg-neutro';
  return 'bg-brand';
};

const CABECALHO = 'px-3 py-2 text-[11px] font-semibold text-texto';

function BarraAvanco({ fase }) {
  return (
    <div
      role="progressbar"
      aria-label={`Avanço de ${fase.nome}`}
      aria-valuemin={0}
      aria-valuemax={100}
      aria-valuenow={Math.round(limitarPercentual(fase.percentualConcluido))}
      className="h-1 w-14 overflow-hidden rounded-full bg-superficie-alta"
    >
      <div
        className={`h-full rounded-full ${corBarraAvanco(fase.situacao)}`}
        style={{ width: `${limitarPercentual(fase.percentualConcluido)}%` }}
      />
    </div>
  );
}

function MiniLinhaDoTempo({ fase, limites }) {
  const { esquerda, largura } = posicaoNaLinhaDoTempo(fase, limites);
  const periodo = `${formatarDataCurta(fase.inicioPrevisto)} a ${formatarDataCurta(fase.fimPrevisto)}`;
  return (
    <div className="flex items-center gap-2">
      <span className="w-9 text-right text-[10px] tabular-nums text-texto-suave">
        {formatarPercentualInteiro(fase.percentualConcluido)}
      </span>
      <div
        role="img"
        aria-label={`Período previsto de ${fase.nome}: ${periodo}`}
        title={`Previsto: ${periodo}`}
        className="relative h-px w-28 bg-borda-forte"
      >
        <span
          className={`absolute top-1/2 h-2 -translate-y-1/2 rounded-full ${COR_BARRA_PRAZO[fase.situacao] ?? 'bg-neutro'}`}
          style={{ left: `${esquerda}%`, width: `${largura}%` }}
        />
      </div>
    </div>
  );
}

function StatusFase({ codigo }) {
  const { rotulo, tom } = situacao(codigo);
  return (
    <span className="inline-flex items-center gap-1.5 text-xs text-texto">
      <span className={`h-1.5 w-1.5 rounded-full ${COR_PONTO[tom]}`} aria-hidden="true" />
      {rotulo}
    </span>
  );
}

/**
 * Tabela de linha do tempo.
 * Fases com avanço, barra no período previsto, término, situação do prazo, dias de atraso.
 */
export default function LinhaDoTempo({
  fases,
  filtradas,
  limites,
  busca,
  onBusca,
  mostrarTodas,
  onAlternarMostrarTodas,
  acoesDaFase,
}) {
  const visiveis = mostrarTodas ? filtradas : filtradas.slice(0, LIMITE_LINHAS_INICIAL);
  const temMais = filtradas.length > LIMITE_LINHAS_INICIAL;

  return (
    <section className="flex flex-col rounded-xl border border-borda bg-superficie shadow-sm lg:col-span-2">
      <header className="flex flex-wrap items-center justify-between gap-3 p-5">
        <h2 className="text-lg font-semibold text-texto">Linha do Tempo</h2>
        <label className="relative w-full md:w-72">
          <span className="sr-only">Buscar atividade</span>
          <Search
            size={15}
            className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-texto-suave"
            aria-hidden="true"
          />
          <input
            type="search"
            value={busca}
            onChange={(e) => onBusca(e.target.value)}
            placeholder="Buscar por código ou nome"
            className="min-h-[44px] w-full rounded-lg border border-borda-forte bg-fundo pl-9 pr-3 text-sm text-texto outline-none placeholder:text-texto-fraco focus:ring-2 focus:ring-brand md:min-h-[36px]"
          />
        </label>
      </header>

      {fases.length === 0 && (
        <div className="px-5 pb-5">
          <EmptyState mensagem="Nenhuma fase cadastrada. Adicione a primeira fase para montar o cronograma." />
        </div>
      )}
      {fases.length > 0 && filtradas.length === 0 && (
        <div className="px-5 pb-5">
          <EmptyState mensagem="Nenhuma atividade encontrada para os filtros atuais." />
        </div>
      )}

      {filtradas.length > 0 && (
        <div className="overflow-x-auto">
          <table className="w-full min-w-[860px] text-xs">
            <thead className="text-left">
              <tr>
                <th className={`${CABECALHO} pl-5`}>Código</th>
                <th className={CABECALHO}>Fase</th>
                <th className={CABECALHO}>Duração</th>
                <th className={CABECALHO}>Avanço</th>
                <th className={CABECALHO}>Linha do tempo</th>
                <th className={CABECALHO}>Término</th>
                <th className={CABECALHO}>Status</th>
                <th className={`${CABECALHO} text-right`}>Dias</th>
                <th className="px-2 py-2">
                  <span className="sr-only">Ações</span>
                </th>
              </tr>
            </thead>
            <tbody>
              {visiveis.map((fase) => {
                const dias = diasDeDesvio(fase);
                return (
                  <tr key={fase.id} className="border-t border-borda">
                    <td className="py-3 pl-5 pr-3 text-texto">{fase.codigo}</td>
                    <td className="px-3 py-3 text-texto">{fase.nome}</td>
                    <td className="px-3 py-3 text-texto">{fase.duracaoDias} d</td>
                    <td className="px-3 py-3">
                      <BarraAvanco fase={fase} />
                    </td>
                    <td className="px-3 py-3">
                      <MiniLinhaDoTempo fase={fase} limites={limites} />
                    </td>
                    <td className="px-3 py-3 text-texto">
                      {formatarDataCurta(fase.fimReal ?? fase.fimPrevisto)}
                    </td>
                    <td className="px-3 py-3">
                      <StatusFase codigo={fase.situacao} />
                    </td>
                    <td
                      className={`px-3 py-3 text-right font-semibold ${
                        dias == null ? 'text-texto-fraco' : 'text-perigo'
                      }`}
                    >
                      {dias == null ? '-' : dias}
                    </td>
                    <td className="px-2 py-1 text-right">
                      <FaseAcoesMenu
                        descricaoFase={`${fase.codigo} ${fase.nome}`}
                        acoes={acoesDaFase(fase)}
                      />
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}

      <footer className="mt-auto flex flex-wrap items-center justify-between gap-2 border-t border-borda px-5 py-3 text-xs text-texto-suave">
        <span>
          Exibindo {visiveis.length} de {pluralizar(filtradas.length, 'atividade', 'atividades')}
        </span>
        {temMais && (
          <button
            type="button"
            onClick={onAlternarMostrarTodas}
            className="font-medium text-texto hover:text-brand-claro"
          >
            {mostrarTodas ? 'Mostrar menos' : 'Ver cronograma completo'}
          </button>
        )}
      </footer>
    </section>
  );
}
