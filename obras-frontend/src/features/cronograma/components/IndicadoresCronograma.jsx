import { AlertTriangle, BarChart3, CheckCircle2 } from 'lucide-react';
import Badge from '../../../shared/components/ui/Badge.jsx';
import { formatarPercentualComSinal } from '../../../shared/utils/formatadores.js';
import {
  formatarPercentualInteiro,
  limitarPercentual,
  pluralizar,
  severidadeAtrasos,
} from '../utils/cronograma.js';

const TONS_ICONE = {
  brand: 'bg-brand-fundo text-brand',
  sucesso: 'bg-sucesso-fundo text-sucesso',
  perigo: 'bg-perigo-fundo text-perigo',
};

function BarraProgresso({ valor, rotulo }) {
  const largura = limitarPercentual(valor);
  return (
    <div
      role="progressbar"
      aria-label={rotulo}
      aria-valuemin={0}
      aria-valuemax={100}
      aria-valuenow={Math.round(largura)}
      className="mt-1 h-1.5 w-full overflow-hidden rounded-full bg-superficie-alta"
    >
      <div className="h-full rounded-full bg-sucesso" style={{ width: `${largura}%` }} />
    </div>
  );
}

function Indicador({ icone: Icone, tom, titulo, valor, detalhe, selo, progresso }) {
  return (
    <div className="flex flex-col gap-2 p-5 md:p-6">
      <div className="flex items-start gap-3">
        <span
          className={`flex h-9 w-9 shrink-0 items-center justify-center rounded-lg ${TONS_ICONE[tom]}`}
        >
          <Icone size={18} aria-hidden="true" />
        </span>
        <p className="min-w-0 flex-1 text-[10px] font-medium uppercase leading-tight tracking-wider text-texto-suave">
          {titulo}
        </p>
        {selo}
      </div>
      <p className="mt-1 text-2xl font-semibold text-texto md:text-3xl">{valor}</p>
      <p className="text-sm text-texto-suave">{detalhe}</p>
      {progresso != null && <BarraProgresso valor={progresso} rotulo={titulo} />}
    </div>
  );
}

/**
 * Avanço físico, atividades concluídas e atrasadas
 */
export default function IndicadoresCronograma({ indicadores }) {
  const {
    percentualGeral,
    variacaoPlano,
    totalAtividades,
    concluidas,
    noPrazo,
    atrasadas,
    desvioPrazoDias,
  } = indicadores;

  const percentualConcluidas = totalAtividades ? (concluidas / totalAtividades) * 100 : 0;
  const percentualNoPrazo = totalAtividades ? (noPrazo / totalAtividades) * 100 : 0;
  const severidade = severidadeAtrasos(atrasadas);

  return (
    <section
      aria-label="Indicadores do cronograma"
      className="grid divide-y divide-borda rounded-xl border border-borda bg-superficie shadow-sm md:grid-cols-3 md:divide-x md:divide-y-0"
    >
      <Indicador
        icone={BarChart3}
        tom="brand"
        titulo="Avanço físico"
        valor={formatarPercentualInteiro(percentualGeral)}
        detalhe={`${concluidas} de ${totalAtividades} atividades concluídas`}
        progresso={percentualGeral}
        selo={
          <Badge tom={variacaoPlano >= 0 ? 'amarelo' : 'vermelho'}>
            {formatarPercentualComSinal(variacaoPlano)} vs plano
          </Badge>
        }
      />
      <Indicador
        icone={CheckCircle2}
        tom="sucesso"
        titulo="Atividades concluídas"
        valor={`${concluidas} de ${totalAtividades}`}
        detalhe={`${formatarPercentualInteiro(percentualNoPrazo)} dentro do prazo planejado`}
        progresso={percentualConcluidas}
        selo={<Badge tom="verde">{noPrazo} NO PRAZO</Badge>}
      />
      <Indicador
        icone={AlertTriangle}
        tom="perigo"
        titulo="Atividades atrasadas"
        valor={pluralizar(atrasadas, 'atividade', 'atividades')}
        detalhe={
          desvioPrazoDias > 0
            ? `Estimativa de +${desvioPrazoDias} dias no término da obra`
            : 'Nenhum atraso previsto no término da obra'
        }
        selo={<Badge tom={severidade.tom}>{severidade.rotulo}</Badge>}
      />
    </section>
  );
}
