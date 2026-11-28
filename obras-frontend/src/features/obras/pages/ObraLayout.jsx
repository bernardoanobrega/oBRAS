import { Home } from 'lucide-react';
import { Link, NavLink, Outlet, useParams } from 'react-router-dom';
import { ABAS_OBRA } from '../../../app/nav.js';
import { usePermissao } from '../../../shared/auth/usePermissao.js';
import Spinner from '../../../shared/components/ui/Spinner.jsx';

/** Painel da obra: abas filtradas pelas permissões efetivas do usuário NESTA obra. */
export default function ObraLayout() {
  const { obraId } = useParams();
  const { pode, carregando } = usePermissao(obraId);

  if (carregando) return <Spinner className="mt-16" />;
  const abas = ABAS_OBRA.filter((a) => pode(a.modulo, 'VISUALIZAR'));

  return (
    <div>
      <nav className="migalha" aria-label="Trilha de navegação">
        <Home size={13} aria-hidden="true" />
        <span>Você está em:</span>
        <Link to="/obras">Obras</Link>
        <span aria-hidden="true">›</span>
        <b>Obra #{obraId}</b>
      </nav>
      <h1 className="mb-3 mt-3 text-xl font-normal">
        Detalhe de <b className="font-bold">Obra</b>
      </h1>
      <nav className="mb-4 flex gap-1 overflow-x-auto border-b border-borda" aria-label="Abas da obra">
        {abas.map((a) => (
          <NavLink
            key={a.path}
            to={a.path}
            className={({ isActive }) =>
              `whitespace-nowrap px-4 py-3 text-sm font-medium ${
                isActive ? 'border-b-2 border-brand text-brand-claro' : 'text-texto-suave hover:text-texto'
              }`
            }
          >
            {a.label}
          </NavLink>
        ))}
      </nav>
      <Outlet />
    </div>
  );
}
