import { NavLink } from 'react-router-dom';
import { version } from '../../../../package.json';
import Logo from '../marca/Logo.jsx';
import { useMenu } from './useMenu.js';

const AMBIENTE = import.meta.env.PROD ? 'Produção' : 'Desenvolvimento';
const VERSAO_PRINCIPAL = `v${version.split('.')[0]}`;

/** Menu lateral do desktop, no visual do protótipo do Figma. */
export default function Sidebar() {
  const itens = useMenu();
  return (
    <aside className="hidden w-60 shrink-0 flex-col bg-menu md:flex">
      <div className="flex h-14 shrink-0 items-center border-b border-menu-ativo px-5">
        <Logo className="h-11 w-auto" />
      </div>

      <p className="px-7 pb-4 pt-7 text-sm font-semibold uppercase tracking-wide text-menu-secao">
        Menu principal
      </p>
      <nav aria-label="Menu principal" className="flex flex-1 flex-col gap-2 overflow-y-auto px-3">
        {itens.map(({ to, label, icon: Icon }) => (
          <NavLink
            key={to}
            to={to}
            className={({ isActive }) =>
              `flex min-h-[44px] items-center gap-3 rounded-lg border-l-2 px-3 text-sm font-medium transition ${
                isActive
                  ? 'border-brand bg-menu-ativo text-texto-forte'
                  : 'border-transparent text-menu-texto hover:bg-menu-ativo'
              }`
            }
          >
            <Icon size={18} aria-hidden="true" />
            {label}
          </NavLink>
        ))}
      </nav>

      <footer className="flex items-center gap-3 border-t border-menu-borda px-6 py-4">
        <span className="flex h-8 w-8 items-center justify-center rounded-full bg-menu-destaque text-xs font-medium text-menu-claro">
          {VERSAO_PRINCIPAL}
        </span>
        <div>
          <p className="text-xs font-medium text-menu-rodape">Versão {version}</p>
          <p className="text-xs text-menu-fraco">{AMBIENTE}</p>
        </div>
      </footer>
    </aside>
  );
}
