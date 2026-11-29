import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import Badge from '../../../shared/components/ui/Badge.jsx';
import Modal from '../../../shared/components/ui/Modal.jsx';
import Spinner from '../../../shared/components/ui/Spinner.jsx';
import ErrorState from '../../../shared/components/feedback/ErrorState.jsx';
import { mensagemErro, requisicaoCancelada } from '../../../shared/api/http.js';
import { formatarMoeda, formatarPercentual } from '../../../shared/utils/formatadores.js';
import { detalharAlerta } from '../api/dashboardApi.js';
import { formatarValor, nivelAlerta, rotaDoAlerta, textoDesvioPrazo } from '../utils/dashboard.js';

function Dado({ rotulo, valor }) {
  return (
    <div className="rounded-lg border border-borda bg-fundo px-3 py-2">
      <dt className="text-xs text-texto-fraco">{rotulo}</dt>
      <dd className="text-sm font-medium text-texto">{valor}</dd>
    </div>
  );
}

function DadosDaObra({ obra }) {
  return (
    <section aria-label="Dados consolidados da obra">
      <h3 className="mb-2 text-sm font-semibold text-texto">Dados consolidados da obra</h3>
      <dl className="grid grid-cols-2 gap-2 md:grid-cols-3">
        <Dado rotulo="Orçado" valor={formatarMoeda(obra.totalOrcado)} />
        <Dado rotulo="Realizado" valor={formatarMoeda(obra.totalRealizado)} />
        <Dado rotulo="Executado" valor={formatarPercentual(obra.percentualExecutado)} />
        <Dado rotulo="Avanço físico" valor={formatarPercentual(obra.avancoFisico)} />
        <Dado rotulo="Avanço planejado" valor={formatarPercentual(obra.avancoPlanejado)} />
        <Dado rotulo="Desvio de prazo" valor={textoDesvioPrazo(obra.desvioPrazoDias)} />
      </dl>
    </section>
  );
}

function ItensRelacionados({ itens }) {
  if (itens.length === 0) return null;
  return (
    <section aria-label="Itens que geraram o alerta">
      <h3 className="mb-2 text-sm font-semibold text-texto">Itens que geraram o alerta</h3>
      <ul className="max-h-64 divide-y divide-borda overflow-y-auto rounded-lg border border-borda">
        {itens.map((item, indice) => (
          <li key={`${indice}-${item.titulo}`} className="px-3 py-2">
            <p className="text-sm font-medium text-texto">{item.titulo}</p>
            <p className="mt-0.5 flex flex-wrap gap-x-4 gap-y-1 text-xs text-texto-suave">
              {item.valores.map((valor) => (
                <span key={valor.rotulo}>
                  {valor.rotulo}: <span className="text-texto">{formatarValor(valor)}</span>
                </span>
              ))}
            </p>
          </li>
        ))}
      </ul>
    </section>
  );
}

/** RF-13: detalhe do alerta, com os dados consolidados da obra e os itens que o motivaram. */
export default function AlertaDetalheModal({ alerta, onFechar }) {
  const [detalhe, setDetalhe] = useState(null);
  const [erro, setErro] = useState(null);

  useEffect(() => {
    if (!alerta) return undefined;
    const controle = new AbortController();
    setDetalhe(null);
    setErro(null);
    detalharAlerta(alerta.obraId, alerta.tipo, controle.signal)
      .then(setDetalhe)
      .catch((e) => {
        if (!requisicaoCancelada(e)) setErro(mensagemErro(e));
      });
    return () => controle.abort();
  }, [alerta]);

  const nivel = nivelAlerta(alerta?.nivel);

  return (
    <Modal
      aberto={alerta != null}
      onFechar={onFechar}
      titulo={alerta?.titulo ?? ''}
      largura="max-w-2xl"
    >
      {alerta && (
        <div className="space-y-4">
          <div className="flex flex-wrap items-center gap-2">
            <Badge tom={nivel.tom}>{nivel.rotulo}</Badge>
            <span className="text-sm text-texto-suave">{alerta.obraNome}</span>
          </div>
          <p className="text-sm text-texto">{alerta.mensagem}</p>
          {erro && <ErrorState mensagem={erro} />}
          {!erro && !detalhe && <Spinner className="my-6" />}
          {detalhe && (
            <>
              <DadosDaObra obra={detalhe.obra} />
              <ItensRelacionados itens={detalhe.itens} />
            </>
          )}
          <div className="flex justify-end">
            <Link
              to={rotaDoAlerta(alerta)}
              className="inline-flex min-h-[44px] items-center rounded-lg bg-brand px-4 text-sm font-medium text-fundo hover:bg-brand-claro md:min-h-[36px]"
            >
              Abrir na obra
            </Link>
          </div>
        </div>
      )}
    </Modal>
  );
}
