import { Home } from 'lucide-react';
import { Link, useLocation } from 'react-router-dom';
import { TITULO_ABA_OBRA, TITULO_PAGINA } from '../../../app/nav.js';

const inicio = { label: 'Início', to: '/' };

function itensDaRota(pathname) {
  const partes = pathname.split('/').filter(Boolean);
  if (!partes.length) return [{ label: 'Início' }];
  if (partes[0] === 'login') return [inicio, { label: 'Entrar' }];

  if (partes[0] === 'obras' && partes[1]) {
    const itens = [
      inicio,
      { label: 'Obras', to: '/obras' },
      {
        label: `Obra #${partes[1]}`,
        to: partes[2] ? `/obras/${partes[1]}` : undefined,
      },
    ];
    const aba = TITULO_ABA_OBRA[partes[2]];
    if (aba) itens.push({ label: aba });
    return itens;
  }

  const titulo = TITULO_PAGINA[`/${partes[0]}`] ?? 'Página não encontrada';
  return [inicio, { label: titulo }];
}

export default function Migalha() {
  const { pathname } = useLocation();
  const itens = itensDaRota(pathname);
  const atual = itens.length - 1;

  return (
    <nav className="migalha" aria-label="Trilha de navegação">
      <Home size={13} aria-hidden="true" />
      <span>Você está em:</span>
      {itens.map((item, indice) => (
        <span key={`${item.label}-${indice}`} className="migalha-item">
          {indice > 0 && <span aria-hidden="true">›</span>}
          {indice === atual ? (
            <h1 className="migalha-atual">{item.label}</h1>
          ) : item.to ? (
            <Link to={item.to}>{item.label}</Link>
          ) : (
            <span>{item.label}</span>
          )}
        </span>
      ))}
    </nav>
  );
}
