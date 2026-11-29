import { CalendarDays, CircleDollarSign, Users } from 'lucide-react';
import { formatarMoeda } from '../../../../shared/utils/formatadores.js';
import { apresentarKpi, calcularKpi, tooltipFonte } from '../../adapters/adaptarKpi.js';
import { CARD } from './tokens.js';

function textoPercentual(apresentacao) {
  if (!apresentacao.disponivel) return 'Não disponível';
  return `${Number(apresentacao.valor).toLocaleString('pt-BR', { maximumFractionDigits: 1 })}%`;
}

function textoMoeda(apresentacao) {
  return apresentacao.disponivel ? formatarMoeda(apresentacao.valor) : 'Não disponível';
}

export default function KpiCard({ icon: Icon, titulo, badge = 'SIMULADO', tooltip, rodape = null, children }) {
  const tituloTooltip = tooltip ?? tooltipFonte(badge === 'SIMULADO' ? 'SIMULADO' : null);

  return (
    <article className={`${CARD} kpi`}>
      <header className="cab">
        <span className="icone-circ">
          <Icon size={17} />
        </span>
        <h3>{titulo}</h3>
      </header>
      <div>{children}</div>
      <footer className="rodape-kpi">
        {badge ? (
          <span className="tag-pill" title={tituloTooltip}>
            {badge}
          </span>
        ) : (
          <span />
        )}
        {rodape}
      </footer>
    </article>
  );
}

export function KpiGrid({ kpis = {}, maoDeObra = null, acoes = {} }) {
  const fonte = kpis.fonte ?? null;
  const realizado = apresentarKpi(kpis.avancoRealizado, fonte);
  const previsto = apresentarKpi(kpis.avancoPrevisto, fonte);
  const spi = apresentarKpi(kpis.spi, fonte);
  const orcamento = apresentarKpi(kpis.orcamentoTotal, fonte);
  const executado = apresentarKpi(kpis.executado, fonte);
  const saldo = apresentarKpi(calcularKpi((total, gasto) => total - gasto, kpis.orcamentoTotal, kpis.executado), fonte);
  const consumido = apresentarKpi(
    calcularKpi((gasto, total) => (total === 0 ? null : (gasto / total) * 100), kpis.executado, kpis.orcamentoTotal),
    fonte,
  );
  const desvio = apresentarKpi(calcularKpi((real, planejado) => real - planejado, kpis.avancoRealizado, kpis.avancoPrevisto), fonte);
  const fonteMaoDeObra = maoDeObra?.fonte ?? fonte;
  const presentes = apresentarKpi(maoDeObra?.presentesHoje ?? kpis.maoDeObraTotal, fonteMaoDeObra);
  const vsOntem = apresentarKpi(maoDeObra?.vsOntem ?? kpis.vsOntem, fonteMaoDeObra);
  const comparacao =
    realizado.disponivel && previsto.disponivel
      ? `realizado vs. ${textoPercentual(previsto)} previsto`
      : 'realizado vs. previsto';

  return (
    <section className="grid grid-cols-1 gap-6 md:grid-cols-2 xl:grid-cols-3">
      <KpiCard icon={CalendarDays} titulo="AVANÇO FÍSICO DO CRONOGRAMA" badge={fonte} rodape={acoes.cronograma}>
        <p className="valor">
          <b>{textoPercentual(realizado)}</b>
          <small>{comparacao}</small>
        </p>
        <div className="linhas">
          <div>
            <span>Realizado</span>
            <b>{textoPercentual(realizado)}</b>
          </div>
          <div>
            <span>Previsto</span>
            <b>{textoPercentual(previsto)}</b>
          </div>
          <div>
            <span>Desvio · SPI</span>
            <b>
              {desvio.disponivel ? textoPercentual(desvio) : '—'} ·{' '}
              {spi.disponivel ? Number(spi.valor).toLocaleString('pt-BR') : 'Não disponível'}
            </b>
          </div>
        </div>
      </KpiCard>

      <KpiCard icon={CircleDollarSign} titulo="RESUMO ORÇAMENTÁRIO E FINANCEIRO" badge={fonte} rodape={acoes.orcamento}>
        <p className="valor">
          <b>{textoMoeda(orcamento)}</b>
          <small>orçamento total</small>
        </p>
        <div className="linhas">
          <div>
            <span>Executado</span>
            <b>{textoMoeda(executado)}</b>
          </div>
          <div>
            <span>Saldo restante</span>
            <b>{textoMoeda(saldo)}</b>
          </div>
          <div>
            <span>Orçamento consumido</span>
            <b>{consumido.disponivel ? textoPercentual(consumido) : '—'}</b>
          </div>
        </div>
      </KpiCard>

      <KpiCard icon={Users} titulo="MÃO DE OBRA NO CANTEIRO" badge={fonteMaoDeObra} rodape={acoes.equipe}>
        <p className="valor">
          <b>{presentes.disponivel ? presentes.valor : 'Não disponível'}</b>
          {presentes.disponivel && ' operário'}
          <small>presente hoje</small>
        </p>
        <div className="linhas">
          <div>
            <span>Total presente no canteiro</span>
            <b>{presentes.disponivel ? presentes.valor : 'Não disponível'}</b>
          </div>
          <div>
            <span>Comparação</span>
            <span className="tag-pill neutra">
              {vsOntem.disponivel
                ? `${Number(vsOntem.valor) >= 0 ? '+' : ''}${vsOntem.valor} vs. ontem`
                : 'Sem comparação'}
            </span>
          </div>
        </div>
      </KpiCard>
    </section>
  );
}
