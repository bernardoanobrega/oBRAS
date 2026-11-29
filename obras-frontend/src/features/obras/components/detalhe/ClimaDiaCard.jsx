import { CalendarDays, Cloud, CloudRain, Sun } from 'lucide-react';
import { Badge } from './primitivos.jsx';

const ICONES = {
  sun: Sun,
  cloud: Cloud,
  cloudRain: CloudRain,
  calendar: CalendarDays,
};

export default function ClimaDiaCard({ clima }) {
  const info = clima ?? {};
  const Icon = ICONES[info.icone] ?? Sun;

  return (
    <div className="clima">
      <div className="esq">
        <span className="icone-circ amarelo">
          <Icon size={18} />
        </span>
        <div>
          <p className="text-sm font-semibold text-texto">{info.condicao ?? '—'}</p>
          <p className="text-xs text-texto-fraco">{info.data ?? '—'}</p>
        </div>
      </div>
      <Badge tom={info.tom ?? 'neutral'} dot>
        {info.badge ?? '—'}
      </Badge>
    </div>
  );
}
