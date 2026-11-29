import { ChevronRight } from 'lucide-react';
import Badge from '../../../shared/components/ui/Badge.jsx';
import { nivelAlerta } from '../utils/dashboard.js';

const MARCADOR_DO_NIVEL = { CRITICO: 'bg-perigo', ATENCAO: 'bg-brand' };

/** Alertas das obras (RF-11), críticos primeiro. Cada um abre o detalhe (RF-13). */
export default function ListaAlertas({ alertas, onSelecionar }) {
  const criticos = alertas.filter(({ nivel }) => nivel === 'CRITICO').length;

  return (
    <section className="rounded-xl border border-borda bg-superficie shadow-sm">
      <header className="flex flex-wrap items-center justify-between gap-2 px-5 py-4">
        <h2 className="text-lg font-semibold text-texto">Alertas</h2>
        {criticos > 0 && (
          <Badge tom="vermelho">
            {criticos} {criticos === 1 ? 'crítico' : 'críticos'}
          </Badge>
        )}
      </header>
      {alertas.length === 0 ? (
        <p className="px-5 pb-5 text-sm text-texto-suave">
          Nenhum alerta nas obras ativas. Orçamento, prazo, estoque e equipamentos dentro do
          esperado.
        </p>
      ) : (
        <ul className="divide-y divide-borda border-t border-borda">
          {alertas.map((alerta) => (
            <li key={`${alerta.obraId}-${alerta.tipo}`}>
              <button
                type="button"
                onClick={() => onSelecionar(alerta)}
                className="flex min-h-[44px] w-full items-start gap-3 px-5 py-3 text-left hover:bg-superficie-alta focus:outline-none focus-visible:ring-2 focus-visible:ring-brand"
              >
                <span
                  aria-hidden="true"
                  className={`mt-1.5 h-2 w-2 shrink-0 rounded-full ${MARCADOR_DO_NIVEL[alerta.nivel] ?? 'bg-neutro'}`}
                />
                <span className="min-w-0 flex-1">
                  <span className="flex flex-wrap items-center gap-2">
                    <span className="font-medium text-texto">{alerta.titulo}</span>
                    <span className="sr-only">{nivelAlerta(alerta.nivel).rotulo}</span>
                  </span>
                  <span className="block text-xs text-texto-suave">{alerta.obraNome}</span>
                  <span className="mt-1 block text-sm text-texto-suave">{alerta.mensagem}</span>
                </span>
                <ChevronRight
                  size={16}
                  aria-hidden="true"
                  className="mt-1 shrink-0 text-texto-fraco"
                />
              </button>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
