import { useState } from 'react';
import { Eye, EyeOff } from 'lucide-react';

/**
 * Campo de senha com botão de mostrar/ocultar. Mesmo visual do Input.
 * Só muda o que aparece na tela (type password/text); o valor enviado é o mesmo.
 * visivelInicial existe para teste.
 */
export default function CampoSenha({ label, erro, id, className = '', visivelInicial = false, ...props }) {
  const [visivel, setVisivel] = useState(visivelInicial);
  const campo = id || props.name;
  const Icone = visivel ? EyeOff : Eye;

  return (
    <div className={className}>
      {label && (
        <label htmlFor={campo} className="mb-1 block text-sm font-medium text-texto">
          {label}
        </label>
      )}
      <div className="relative">
        <input
          id={campo}
          className={`min-h-[44px] w-full rounded-lg border bg-fundo pl-3 pr-11 text-sm text-texto outline-none placeholder:text-texto-fraco focus:ring-2 focus:ring-brand md:min-h-[36px] ${
            erro ? 'border-perigo' : 'border-borda-forte'
          }`}
          {...props}
          type={visivel ? 'text' : 'password'}
        />
        <button
          type="button"
          onClick={() => setVisivel((v) => !v)}
          aria-label={visivel ? 'Ocultar senha' : 'Mostrar senha'}
          aria-pressed={visivel}
          className="absolute inset-y-0 right-0 grid w-11 place-items-center rounded-r-lg text-texto-suave hover:text-texto"
        >
          <Icone size={18} />
        </button>
      </div>
      {erro && <p className="mt-1 text-xs text-perigo">{erro}</p>}
    </div>
  );
}
