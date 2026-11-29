import { Activity, AlertTriangle, Building2, Wallet } from 'lucide-react';
import Badge from '../../../shared/components/ui/Badge.jsx';
import { formatarMoeda, formatarPercentual } from '../../../shared/utils/formatadores.js';
import { contar } from '../utils/dashboard.js';
import BarraProgresso from './BarraProgresso.jsx';

// Quadrado atrás do ícone, na cor do indicador (mesmo padrão das outras telas).
const TONS_ICONE = {
  brand: 'bg-brand-fundo text-brand',
  sucesso: 'bg-sucesso-fundo text-sucesso',
  perigo: 'bg-perigo-fundo text-perigo',
  info: 'bg-info-fundo text-info',
};

const LIMITE_EXECUCAO = 100;

function Indicador({ icone: Icone, tom, titulo, valor, detalhe, selo, children }) {
  return (
    <div className="flex flex-col gap-3 p-5 md:p-6">
      <div className="flex flex-wrap items-center gap-3">
        <span
          className={`flex h-9 w-9 shrink-0 items-center justify-center rounded-lg ${TONS_ICONE[tom]}`}
        >
          <Icone size={18} aria-hidden="true" />
        </span>
        <p className="text-xs font-medium uppercase tracking-wide text-texto-suave">{titulo}</p>
        {selo && <span className="ml-auto">{selo}</span>}
      </div>
      <p className="text-2xl font-semibold text-texto md:text-3xl">{valor}</p>
      <p className="text-sm text-texto-suave">{detalhe}</p>
      {children}
    </div>
  );
}

/** Indicadores consolidados da carteira de obras (RF-12). */
export default function IndicadoresDashboard({ resumo }) {
  const acimaDoOrcado = (resumo.percentualExecutado ?? 0) > LIMITE_EXECUCAO;
  const possuiCriticos = resumo.alertasCriticos > 0;

  return (
    <section
      aria-label="Indicadores consolidados das obras"
      className="grid divide-y divide-borda rounded-xl border border-borda bg-superficie shadow-sm md:grid-cols-2 md:divide-y-0 xl:grid-cols-4 xl:divide-x"
    >
      <Indicador
        icone={Building2}
        tom="info"
        titulo="Obras ativas"
        valor={resumo.obrasAtivas}
        detalhe={`${contar(resumo.totalObras, 'obra', 'obras')} no total · concluídas e canceladas não geram alertas`}
      />
      <Indicador
        icone={Wallet}
        tom={acimaDoOrcado ? 'perigo' : 'brand'}
        titulo="Orçamento das obras ativas"
        valor={formatarMoeda(resumo.totalOrcado)}
        detalhe={`Realizado ${formatarMoeda(resumo.totalRealizado)} · ${formatarPercentual(
          resumo.percentualExecutado,
        )} executado`}
      >
        <BarraProgresso
          percentual={resumo.percentualExecutado}
          tom={acimaDoOrcado ? 'perigo' : 'brand'}
          rotulo="Execução financeira consolidada"
        />
      </Indicador>
      <Indicador
        icone={Activity}
        tom="sucesso"
        titulo="Avanço físico médio"
        valor={formatarPercentual(resumo.avancoFisicoMedio)}
        detalhe="Média das obras ativas com cronograma"
      >
        <BarraProgresso percentual={resumo.avancoFisicoMedio} rotulo="Avanço físico médio" />
      </Indicador>
      <Indicador
        icone={AlertTriangle}
        tom={possuiCriticos ? 'perigo' : 'sucesso'}
        titulo="Alertas críticos"
        valor={resumo.alertasCriticos}
        detalhe={`${contar(resumo.alertasAtencao, 'alerta', 'alertas')} de atenção`}
        selo={
          <Badge tom={possuiCriticos ? 'vermelho' : 'verde'}>
            {possuiCriticos ? 'Ação necessária' : 'Sem críticos'}
          </Badge>
        }
      />
    </section>
  );
}
