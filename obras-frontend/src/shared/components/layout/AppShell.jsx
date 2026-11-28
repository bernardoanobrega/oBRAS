import { useState } from 'react';
import { Link, Outlet, useLocation, useNavigate } from 'react-router-dom';
import { ArrowRight, LogOut } from 'lucide-react';
import Sidebar from './Sidebar.jsx';
import BottomNav from './BottomNav.jsx';
import BarraAcessibilidade from './BarraAcessibilidade.jsx';
import BrandMark from './BrandMark.jsx';
import OfflineBanner from '../feedback/OfflineBanner.jsx';
import { useAuth } from '../../auth/useAuth.js';
import { tituloDaRota } from '../../../app/nav.js';

const QUANTIDADE_INICIAIS = 2;

const iniciais = (nome = '') =>
  nome
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, QUANTIDADE_INICIAIS)
    .map((parte) => parte[0].toUpperCase())
    .join('');

export default function AppShell() {
  const { usuario, sair } = useAuth();
  const { pathname } = useLocation();
  const emObra = /^\/obras\/[^/]+/.test(pathname);
  const navigate = useNavigate();
  const [busca, setBusca] = useState('');

  return (
    <div className="flex h-full flex-col">
      <BarraAcessibilidade />
      <header className="topo">
        <div className="wrap">
          <Link to="/" className="marca" aria-label="Sistema de Gestão de Obras — página inicial">
            <BrandMark />
          </Link>
          <form
            className="busca"
            onSubmit={(evento) => {
              evento.preventDefault();
              navigate(`/obras?q=${encodeURIComponent(busca.trim())}`);
            }}
          >
            <label className="sr-only" htmlFor="busca-gestor">Pesquisar</label>
            <input
              id="busca-gestor"
              type="search"
              value={busca}
              onChange={(evento) => setBusca(evento.target.value)}
              placeholder="Pesquisar obras, contratos, documentos..."
            />
            <button type="submit" className="btn-pill" aria-label="Pesquisar">
              <ArrowRight size={16} aria-hidden="true" />
            </button>
          </form>
          <div className="usuario">
            <div className="info">
              <b>{usuario?.nome}</b>
              {usuario?.login}
            </div>
            <div className="avatar" aria-hidden="true">{iniciais(usuario?.nome)}</div>
            <button type="button" onClick={sair} className="sair btn-pill">
              <LogOut size={16} aria-hidden="true" />
              <span className="esconde-sm">Sair</span>
            </button>
          </div>
        </div>
      </header>
      <OfflineBanner />
      <div className="flex min-h-0 flex-1">
        <Sidebar />
        <div className="flex min-w-0 flex-1 flex-col">
          <main className="min-h-0 flex-1 overflow-y-auto bg-fundo p-4 pb-20 md:p-6 md:pb-6">
            {!emObra && (
              <h1 className="mb-4 truncate text-lg font-semibold text-texto md:text-xl">
                {tituloDaRota(pathname)}
              </h1>
            )}
            <Outlet />
          </main>
        </div>
      </div>
      <BottomNav />
    </div>
  );
}
