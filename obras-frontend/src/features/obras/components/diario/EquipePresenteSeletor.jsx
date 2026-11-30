import { useState } from 'react';
import { Plus, X } from 'lucide-react';

/**
 * Seletor da equipe presente no dia: mostra quem está marcado (etiquetas) e,
 * pelo botão "+", abre a lista de todos os alocados com caixas de marcar.
 * Componente controlado: quem guarda os ids é o formulário (`selecionados` + `onChange`).
 * Ids que não estão mais em `alocacoes` são preservados, para não sumirem do diário sem aviso.
 */
export default function EquipePresenteSeletor({ alocacoes = [], selecionados = [], onChange, erro = null, abertoInicial = false }) {
  const [aberto, setAberto] = useState(abertoInicial);
  const ids = selecionados.map(String);
  const marcados = alocacoes.filter((alocacao) => ids.includes(String(alocacao.id)));
  const todosMarcados = alocacoes.length > 0 && marcados.length === alocacoes.length;

  function alternar(id) {
    const alvo = String(id);
    onChange?.(ids.includes(alvo) ? ids.filter((atual) => atual !== alvo) : [...ids, alvo]);
  }

  function alternarTodos() {
    const daLista = alocacoes.map((alocacao) => String(alocacao.id));
    const foraDaLista = ids.filter((id) => !daLista.includes(id));
    onChange?.(todosMarcados ? foraDaLista : [...foraDaLista, ...daLista]);
  }

  if (alocacoes.length === 0) {
    return <p className="text-xs text-texto-fraco">Sem profissionais alocados.</p>;
  }

  return (
    <div className="space-y-2">
      <div className="flex flex-wrap items-center gap-2">
        {marcados.length === 0 && <span className="text-xs text-texto-fraco">Nenhum presente selecionado.</span>}
        {marcados.map((alocacao) => (
          <span
            key={alocacao.id}
            className="inline-flex items-center gap-1 rounded-full border border-borda bg-superficie-alta py-0.5 pl-3 pr-1 text-xs font-medium text-texto"
          >
            {alocacao.nome}
            <button
              type="button"
              onClick={() => alternar(alocacao.id)}
              aria-label={`Remover ${alocacao.nome}`}
              className="grid size-6 place-items-center rounded-full text-texto-fraco hover:bg-borda hover:text-texto"
            >
              <X size={12} aria-hidden="true" />
            </button>
          </span>
        ))}
        <button
          type="button"
          id="diario-equipe"
          onClick={() => setAberto((valor) => !valor)}
          aria-expanded={aberto}
          aria-controls="diario-equipe-lista"
          className="inline-flex min-h-[44px] items-center gap-1 rounded-full border border-dashed border-borda-forte px-3 text-xs font-semibold text-brand hover:bg-brand-fundo md:min-h-[32px]"
        >
          <Plus size={14} aria-hidden="true" /> Adicionar presentes
        </button>
      </div>

      {aberto && (
        <div id="diario-equipe-lista" className={`rounded-lg border bg-fundo p-2 ${erro ? 'border-perigo' : 'border-borda-forte'}`}>
          <div className="flex items-center justify-between gap-2 border-b border-borda px-1 pb-2">
            <span className="text-xs text-texto-fraco">
              {marcados.length} de {alocacoes.length} alocados
            </span>
            <button type="button" onClick={alternarTodos} className="min-h-[36px] px-2 text-xs font-semibold text-brand">
              {todosMarcados ? 'Desmarcar todos' : 'Marcar todos'}
            </button>
          </div>
          <ul className="max-h-48 overflow-y-auto py-1">
            {alocacoes.map((alocacao) => {
              const idCampo = `diario-equipe-${alocacao.id}`;
              return (
                <li key={alocacao.id}>
                  <label htmlFor={idCampo} className="flex min-h-[44px] cursor-pointer items-center gap-3 rounded-md px-2 text-sm text-texto hover:bg-superficie-alta md:min-h-[36px]">
                    <input
                      type="checkbox"
                      id={idCampo}
                      checked={ids.includes(String(alocacao.id))}
                      onChange={() => alternar(alocacao.id)}
                      className="size-4 accent-brand"
                    />
                    {alocacao.nome}
                  </label>
                </li>
              );
            })}
          </ul>
          <div className="flex justify-end border-t border-borda pt-2">
            <button type="button" onClick={() => setAberto(false)} className="min-h-[36px] px-3 text-xs font-semibold text-brand">
              Concluir
            </button>
          </div>
        </div>
      )}
      {erro && <p className="text-xs text-perigo">{erro}</p>}
    </div>
  );
}
