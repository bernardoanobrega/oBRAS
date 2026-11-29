import { AlertCircle, CheckCircle2, Info } from 'lucide-react';
import { formatarDataIso } from '../../../shared/utils/formatadores.js';
import { pluralizar, resumirMarcos } from '../utils/cronograma.js';

const ESTADOS = {
  CONCLUIDO: { Icone: CheckCircle2, caixa: 'border-sucesso/40 bg-sucesso-fundo text-sucesso' },
  ATRASADO: { Icone: AlertCircle, caixa: 'border-brand/40 bg-brand-fundo text-brand' },
  PENDENTE: { Icone: Info, caixa: 'border-borda bg-superficie-alta text-texto-suave' },
};

/** 
 * Linha do tempo vertical de marcos
 */
export default function MarcosCronograma({ marcos }) {
  const { total, concluidos } = resumirMarcos(marcos);

  return (
    <section className="flex flex-col rounded-xl border border-borda bg-superficie shadow-sm">
      <header className="p-5 pb-3">
        <h2 className="text-sm font-semibold text-texto">Marcos do cronograma</h2>
        <p className="mt-1 text-xs text-texto-suave">
          {pluralizar(total, 'marco', 'marcos')} ·{' '}
          {pluralizar(concluidos, 'concluído', 'concluídos')}
        </p>
      </header>

      {total === 0 ? (
        <p className="px-5 pb-5 text-sm text-texto-suave">
          Os marcos aparecem quando o cronograma tem fases.
        </p>
      ) : (
        <ol className="max-h-[26rem] overflow-y-auto px-5 pb-5">
          {marcos.map((marco, indice) => {
            const { Icone, caixa } = ESTADOS[marco.estado] ?? ESTADOS.PENDENTE;
            const ultimo = indice === marcos.length - 1;
            return (
              <li key={marco.id} className="relative pb-5 pl-11 last:pb-0">
                {!ultimo && (
                  <span
                    className="absolute left-[13px] top-8 bottom-0 w-px bg-borda"
                    aria-hidden="true"
                  />
                )}
                <span
                  className={`absolute left-0 top-0 grid h-7 w-7 place-items-center rounded-full border ${caixa}`}
                  aria-hidden="true"
                >
                  <Icone size={14} />
                </span>
                <p className="text-sm font-semibold text-texto">{marco.rotulo}</p>
                <p className="mt-0.5 text-xs text-texto-fraco">{formatarDataIso(marco.data)}</p>
              </li>
            );
          })}
        </ol>
      )}
    </section>
  );
}
