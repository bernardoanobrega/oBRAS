import { useState } from 'react';
import { Navigate, useLocation, useNavigate } from 'react-router-dom';
import { Boxes, CalendarDays, Calculator, FileText, LogIn } from 'lucide-react';
import { useAuth } from '../../../shared/auth/useAuth.js';
import { mensagemErro } from '../../../shared/api/http.js';
import Button from '../../../shared/components/ui/Button.jsx';
import Input from '../../../shared/components/ui/Input.jsx';
import CampoSenha from '../../../shared/components/ui/CampoSenha.jsx';
import Migalha from '../../../shared/components/layout/Migalha.jsx';
import Logo from '../../../shared/components/marca/Logo.jsx';

// Módulos destacados no painel da marca (escritório e canteiro no mesmo sistema).
const DESTAQUES = [
  { icone: Calculator, titulo: 'Orçamento', texto: 'Orçado x realizado e alertas de estouro.' },
  { icone: CalendarDays, titulo: 'Cronograma', texto: 'Fases, avanço físico e desvios de prazo.' },
  { icone: Boxes, titulo: 'Compras e estoque', texto: 'Pedidos, saldos e materiais em falta.' },
  { icone: FileText, titulo: 'Documentos', texto: 'Contratos, projetos e revisões da obra.' },
];

function Destaque({ icone: Icone, titulo, texto }) {
  return (
    <li className="flex gap-3">
      <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg border border-brand/30 bg-brand-fundo text-brand">
        <Icone size={18} aria-hidden="true" />
      </span>
      <span>
        <span className="block text-sm font-semibold text-texto">{titulo}</span>
        <span className="block text-sm text-texto-suave">{texto}</span>
      </span>
    </li>
  );
}

export default function LoginPage() {
  const { usuario, entrar } = useAuth();
  const navegar = useNavigate();
  const local = useLocation();
  const [login, setLogin] = useState('');
  const [senha, setSenha] = useState('');
  const [erro, setErro] = useState(null);
  const [enviando, setEnviando] = useState(false);

  if (usuario) return <Navigate to={local.state?.de || '/'} replace />;

  async function enviar(e) {
    e.preventDefault();
    setErro(null);
    setEnviando(true);
    try {
      await entrar(login.trim(), senha);
      navegar(local.state?.de || '/', { replace: true });
    } catch (err) {
      setErro(mensagemErro(err));
    } finally {
      setEnviando(false);
    }
  }

  return (
    <div className="flex min-h-full flex-col bg-fundo">
      <div className="border-b border-borda px-4 py-3 lg:px-12">
        <Migalha />
      </div>
      <div className="relative flex flex-1 overflow-hidden">
        <div
          aria-hidden="true"
          className="pointer-events-none absolute -left-40 -top-40 h-[28rem] w-[28rem] rounded-full bg-brand/10 blur-3xl"
        />
        <div
          aria-hidden="true"
          className="pointer-events-none absolute -bottom-48 right-0 h-[32rem] w-[32rem] rounded-full bg-info/5 blur-3xl"
        />

        <section
          aria-label="Sobre o oBRAS"
          className="relative hidden flex-1 flex-col justify-between border-r border-borda bg-gradient-to-br from-menu via-fundo to-fundo p-12 lg:flex xl:p-16"
        >
          <Logo className="h-24 w-auto self-start" />
          <div className="max-w-md space-y-8">
            <div className="space-y-3">
              <p className="text-sm font-semibold uppercase tracking-widest text-brand">
                Plataforma integrada
              </p>
              <p className="text-4xl font-bold leading-tight text-texto">
                Do escritório ao canteiro, cada obra em um só lugar.
              </p>
              <p className="text-texto-suave">
                Acompanhe custos, prazos, materiais e documentos com dados atualizados por quem está
                na obra.
              </p>
            </div>
            <ul className="grid gap-5 sm:grid-cols-2">
              {DESTAQUES.map((destaque) => (
                <Destaque key={destaque.titulo} {...destaque} />
              ))}
            </ul>
          </div>
          <p className="text-xs text-texto-fraco">oBRAS · Gestão integrada de obras</p>
        </section>

        <main className="relative flex flex-1 flex-col items-center justify-center px-4 py-10 lg:max-w-xl xl:max-w-2xl">
          <Logo className="mb-8 h-20 w-auto lg:hidden" />
          <div className="w-full max-w-sm">
            <form
              onSubmit={enviar}
              className="space-y-5 rounded-2xl border border-borda bg-superficie/90 p-6 shadow-xl backdrop-blur md:p-8"
            >
              <div className="space-y-1">
                <h2 className="text-2xl font-bold text-texto">Acesse sua conta</h2>
                <p className="text-sm text-texto-suave">
                  Entre com seu login para acessar suas obras.
                </p>
              </div>
              <Input
                label="Login"
                name="login"
                autoComplete="username"
                value={login}
                onChange={(e) => setLogin(e.target.value)}
                required
              />
              <CampoSenha
                label="Senha"
                name="senha"
                autoComplete="current-password"
                value={senha}
                onChange={(e) => setSenha(e.target.value)}
                required
              />
              {erro && (
                <p
                  role="alert"
                  className="rounded-lg border border-perigo/40 bg-perigo-fundo p-3 text-sm text-perigo"
                >
                  {erro}
                </p>
              )}
              <Button type="submit" className="w-full" disabled={enviando}>
                <LogIn size={16} aria-hidden="true" />
                {enviando ? 'Entrando...' : 'Entrar'}
              </Button>
            </form>
            <p className="mt-6 text-center text-xs text-texto-fraco">
              Acesso restrito a usuários cadastrados. Esqueceu a senha? Fale com o administrador.
            </p>
          </div>
        </main>
      </div>
    </div>
  );
}
