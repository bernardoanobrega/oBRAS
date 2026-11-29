import { Badge } from './primitivos.jsx';

/**
 * Cabeçalho do Painel Detalhes de Obra: dados da obra + as ações que a página entregar (ObraAcoesMenu, L47).
 * Sem botões próprios (auditoria L44): o "plano B" com Editar/Nova Ocorrência não tinha ação.
 */
export default function ObraHeader({ obra, acoes = null }) {
  const campos = [
    ['ART:', obra.art],
    ['Tipologia:', obra.tipologia],
    ['Localização:', obra.localizacao],
    ['Previsão Contratual:', obra.previsao],
  ];

  return (
    <section className="obra-topo" aria-labelledby="titulo-obra">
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

      <div className="acoes">{acoes}</div>
    </section>
  );
}
