import { SlidersHorizontal, Plus } from 'lucide-react';
import { Badge } from './primitivos.jsx';
import { BOTAO_PRIMARIO, BOTAO_SECUNDARIO } from './tokens.js';

/** Cabeçalho do Painel Detalhes de Obra. Ações visuais, condicionadas por permissão; nada é persistido nesta fatia. */
export default function ObraHeader({ obra, pode, acoes }) {
  const campos = [
    ['ART:', obra.art],
    ['Tipologia:', obra.tipologia],
    ['Localização:', obra.localizacao],
    ['Previsão Contratual:', obra.previsao],
  ];

  return (
    <div className="obra-topo">
      <div>
        <div className="flex flex-wrap items-center gap-3">
          <h2 id="titulo-obra" className="text-texto">{obra.nome}</h2>
          <Badge tom={obra.statusTom ?? 'green'} dot>
            {obra.status}
          </Badge>
        </div>
        <dl className="meta">
          {campos.map(([k, v]) => (
            <div key={k} className="flex gap-1.5">
              <dt>{k}</dt>
              <dd><b>{v}</b></dd>
            </div>
          ))}
        </dl>
      </div>

      <div className="acoes">
        {acoes ?? (
          <>
            {pode('DETALHES_OBRA', 'EDITAR') && (
              <button type="button" className={`${BOTAO_SECUNDARIO} min-h-[44px] md:min-h-[36px]`}>
                <SlidersHorizontal size={14} /> Editar Parâmetros
              </button>
            )}
            {pode('DETALHES_OBRA', 'CRIAR') && (
              <button type="button" className={`${BOTAO_PRIMARIO} min-h-[44px] md:min-h-[36px]`}>
                <Plus size={14} /> Nova Ocorrência
              </button>
            )}
          </>
        )}
      </div>
    </div>
  );
}
