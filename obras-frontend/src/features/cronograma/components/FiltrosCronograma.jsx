import { CalendarDays, ChevronDown } from 'lucide-react';
import { PERIODOS } from '../utils/cronograma.js';

function FiltroSelect({ icone: Icone, rotulo, value, onChange, opcoes }) {
  return (
    <label className="relative inline-flex min-w-[9rem] max-w-[18rem] items-center">
      <span className="sr-only">{rotulo}</span>
      {Icone && (
        <Icone
          size={15}
          className="pointer-events-none absolute left-3 text-texto-suave"
          aria-hidden="true"
        />
      )}
      <select
        value={value}
        onChange={onChange}
        className={`min-h-[44px] w-full appearance-none truncate rounded-lg border border-borda-forte bg-superficie py-2 pr-9 text-sm text-texto outline-none focus:ring-2 focus:ring-brand md:min-h-[36px] ${
          Icone ? 'pl-9' : 'pl-3'
        }`}
      >
        {opcoes.map(({ valor, rotulo: texto }) => (
          <option key={valor} value={valor}>
            {texto}
          </option>
        ))}
      </select>
      <ChevronDown
        size={15}
        className="pointer-events-none absolute right-3 text-texto-suave"
        aria-hidden="true"
      />
    </label>
  );
}

/**  
 * Filtros do topo da tela (período e fase)
 */
export default function FiltrosCronograma({ fases, periodo, onPeriodo, faseId, onFase }) {
  const opcoesFase = [
    { valor: '', rotulo: 'Fase · Todas' },
    ...fases.map((fase) => ({
      valor: String(fase.id),
      rotulo: `Fase · ${fase.codigo} ${fase.nome}`,
    })),
  ];

  return (
    <div className="flex flex-wrap items-center gap-3">
      <FiltroSelect
        icone={CalendarDays}
        rotulo="Filtrar por período"
        value={periodo}
        onChange={(e) => onPeriodo(e.target.value)}
        opcoes={PERIODOS}
      />
      <FiltroSelect
        rotulo="Filtrar por fase"
        value={faseId}
        onChange={(e) => onFase(e.target.value)}
        opcoes={opcoesFase}
      />
    </div>
  );
}
