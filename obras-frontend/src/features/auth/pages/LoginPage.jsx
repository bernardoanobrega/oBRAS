import { useState } from 'react';
import { Navigate, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../../../shared/auth/useAuth.js';
import { mensagemErro } from '../../../shared/api/http.js';
import Button from '../../../shared/components/ui/Button.jsx';
import Input from '../../../shared/components/ui/Input.jsx';
import CampoSenha from '../../../shared/components/ui/CampoSenha.jsx';
import BrandMark from '../../../shared/components/layout/BrandMark.jsx';
import Migalha from '../../../shared/components/layout/Migalha.jsx';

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
    <div className="flex min-h-full items-center justify-center p-4">
      <div className="w-full max-w-sm space-y-4">
        <Migalha />
        <form onSubmit={enviar} className="cartao w-full space-y-4 p-6">
          <div className="marca justify-center"><BrandMark /></div>
          <p className="text-center text-sm text-texto-suave">Entre para acessar suas obras</p>
          <Input label="Login" name="login" autoComplete="username" value={login} onChange={(e) => setLogin(e.target.value)} required />
          <CampoSenha label="Senha" name="senha" autoComplete="current-password" value={senha} onChange={(e) => setSenha(e.target.value)} required />
          {erro && <p role="alert" className="rounded bg-perigo-fundo p-2 text-sm text-perigo">{erro}</p>}
          <Button type="submit" className="w-full" disabled={enviando}>
            {enviando ? 'Entrando...' : 'Entrar'}
          </Button>
        </form>
      </div>
    </div>
  );
}
