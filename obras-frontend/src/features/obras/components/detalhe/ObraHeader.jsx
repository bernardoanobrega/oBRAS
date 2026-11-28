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
    <section className="flex flex-col gap-3 md:flex-row md:items-start md:justify-between">
      <div>
        <div className="flex flex-wrap items-center gap-3">
          <h2 className="text-xl font-semibold text-texto">{obra.nome}</h2>
          <Badge tom={obra.statusTom ?? 'green'} dot>
            {obra.status}
          </Badge>
        </div>
        <dl className="mt-2 flex max-w-xl flex-wrap gap-x-4 gap-y-1 text-xs text-texto-fraco">
          {campos.map(([k, v]) => (
            <div key={k} className="flex gap-1.5">
              <dt>{k}</dt>
              <dd className="font-medium text-texto">{v}</dd>
            </div>
          ))}
        </dl>
      </div>

      <div className="flex flex-wrap gap-2">{acoes}</div>
    </section>
  );
}
