import { Link, useNavigate } from 'react-router-dom';
import Badge from '../../../shared/components/ui/Badge.jsx';
import { formatarMoeda, formatarPercentual } from '../../../shared/utils/formatadores.js';
import {
  contar,
  ordenarPorSituacao,
  rotaDaObra,
  rotuloStatusObra,
  situacaoObra,
  textoDesvioPrazo,
} from '../utils/dashboard.js';
import BarraProgresso from './BarraProgresso.jsx';

const LIMITE_EXECUCAO = 100;

function Execucao({ percentual }) {
  if (percentual == null) return <span className="text-texto-fraco">Sem orçamento</span>;
  return (
    <div className="flex min-w-[120px] items-center gap-2">
      <BarraProgresso
        percentual={percentual}
        tom={percentual > LIMITE_EXECUCAO ? 'perigo' : 'brand'}
        rotulo="Execução financeira"
      />
      <span className="w-14 shrink-0 text-right text-xs text-texto-suave">
        {formatarPercentual(percentual)}
      </span>
    </div>
  );
}

function Avanco({ realizado, planejado }) {
  if (realizado == null) return <span className="text-texto-fraco">Sem cronograma</span>;
  return (
    <div className="min-w-[120px] space-y-1">
      <div className="flex items-center gap-2">
        <BarraProgresso
          percentual={realizado}
          tom={realizado < planejado ? 'brand' : 'sucesso'}
          rotulo="Avanço físico"
        />
        <span className="w-14 shrink-0 text-right text-xs text-texto-suave">
          {formatarPercentual(realizado)}
        </span>
      </div>
      <p className="text-xs text-texto-fraco">Planejado {formatarPercentual(planejado)}</p>
    </div>
  );
}

/**
 * Indicadores de prazo e de situação financeira por obra (RF-09, RF-10).
 * A linha inteira abre a obra; o nome continua sendo link para quem navega pelo teclado.
 */
export default function TabelaObras({ obras }) {
  const navegar = useNavigate();

  return (
    <section className="rounded-xl border border-borda bg-superficie shadow-sm">
      <header className="flex items-center justify-between gap-2 px-5 py-4">
        <h2 className="text-lg font-semibold text-texto">Obras</h2>
        <span className="text-xs text-texto-fraco">{contar(obras.length, 'obra', 'obras')}</span>
      </header>
      <div className="overflow-x-auto">
        <table className="w-full min-w-[760px] text-left text-sm">
          <thead className="border-y border-borda bg-superficie-alta text-xs text-texto-suave">
            <tr>
              <th className="px-5 py-3 font-medium">Obra</th>
              <th className="px-3 py-3 font-medium">Orçado</th>
              <th className="px-3 py-3 font-medium">Execução financeira</th>
              <th className="px-3 py-3 font-medium">Avanço físico</th>
              <th className="px-3 py-3 font-medium">Prazo</th>
              <th className="px-5 py-3 font-medium">Situação</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-borda">
            {ordenarPorSituacao(obras).map((obra) => {
              const situacao = situacaoObra(obra.situacao);
              return (
                <tr
                  key={obra.obraId}
                  onClick={() => navegar(rotaDaObra(obra.obraId))}
                  className="cursor-pointer hover:bg-superficie-alta"
                >
                  <td className="px-5 py-3">
                    <Link
                      to={rotaDaObra(obra.obraId)}
                      onClick={(e) => e.stopPropagation()}
                      className="font-medium text-texto hover:text-brand"
                    >
                      {obra.nome}
                    </Link>
                    <p className="text-xs text-texto-fraco">{rotuloStatusObra(obra.status)}</p>
                  </td>
                  <td className="px-3 py-3 text-texto">{formatarMoeda(obra.totalOrcado)}</td>
                  <td className="px-3 py-3">
                    <Execucao percentual={obra.percentualExecutado} />
                  </td>
                  <td className="px-3 py-3">
                    <Avanco realizado={obra.avancoFisico} planejado={obra.avancoPlanejado} />
                  </td>
                  <td
                    className={`px-3 py-3 ${obra.desvioPrazoDias > 0 ? 'text-perigo' : 'text-texto-suave'}`}
                  >
                    {textoDesvioPrazo(obra.desvioPrazoDias)}
                  </td>
                  <td className="px-5 py-3">
                    <Badge tom={situacao.tom}>{situacao.rotulo}</Badge>
                    {obra.quantidadeAlertas > 0 && (
                      <p className="mt-1 text-xs text-texto-fraco">
                        {contar(obra.quantidadeAlertas, 'alerta', 'alertas')}
                      </p>
                    )}
                  </td>
                </tr>
              );
            })}
          </tbody>
        </table>
      </div>
    </section>
  );
}
