import { useEffect, useState } from "react";
import Badge from "../../../shared/components/ui/Badge.jsx";
import Button from "../../../shared/components/ui/Button.jsx";
import Modal from "../../../shared/components/ui/Modal.jsx";
import Spinner from "../../../shared/components/ui/Spinner.jsx";
import EmptyState from "../../../shared/components/feedback/EmptyState.jsx";
import { mensagemErro, requisicaoCancelada } from "../../../shared/api/http.js";
import { formatarDataIso } from "../../../shared/utils/formatadores.js";
import {
  listarHistorico,
  listarObrasVisiveis,
} from "../api/equipamentosApi.js";
import {
  indexarPor,
  rotuloObra,
  situacaoDaAlocacao,
} from "../utils/equipamentos.js";

/** Alocações do equipamento, da mais recente para a mais antiga. */
export default function HistoricoEquipamentoModal({
  aberto,
  equipamento,
  onFechar,
}) {
  const [historico, setHistorico] = useState(null);
  const [obrasPorId, setObrasPorId] = useState({});
  const [erro, setErro] = useState(null);

  useEffect(() => {
    if (!aberto || !equipamento) return undefined;
    const controle = new AbortController();
    setHistorico(null);
    setErro(null);
    Promise.all([
      listarHistorico(equipamento.id, controle.signal),
      listarObrasVisiveis(controle.signal).catch((err) => {
        if (requisicaoCancelada(err)) throw err;
        return [];
      }),
    ])
      .then(([lista, obras]) => {
        setHistorico(lista);
        setObrasPorId(indexarPor(obras, "id"));
      })
      .catch((err) => {
        if (!requisicaoCancelada(err)) setErro(mensagemErro(err));
      });
    return () => controle.abort();
  }, [aberto, equipamento]);

  return (
    <Modal
      aberto={aberto}
      onFechar={onFechar}
      largura="max-w-3xl"
      titulo={`Histórico · ${equipamento?.codigoPatrimonio ?? ""}`}
    >
      {erro && (
        <p
          role="alert"
          className="rounded bg-perigo-fundo p-2 text-sm text-perigo"
        >
          {erro}
        </p>
      )}
      {!erro && !historico && <Spinner className="py-10" />}
      {historico && historico.length === 0 && (
        <EmptyState mensagem="Este equipamento ainda não foi alocado." />
      )}
      {historico && historico.length > 0 && (
        <div className="overflow-x-auto rounded-xl border border-borda">
          <table className="w-full text-sm">
            <thead className="bg-superficie-alta text-left text-texto-suave">
              <tr>
                <th className="px-3 py-2">Obra</th>
                <th className="px-3 py-2">Período</th>
                <th className="px-3 py-2">Prevista</th>
                <th className="px-3 py-2">Situação</th>
                <th className="px-3 py-2">Observações</th>
              </tr>
            </thead>
            <tbody>
              {historico.map((alocacao) => {
                const situacao = situacaoDaAlocacao(alocacao);
                return (
                  <tr key={alocacao.id} className="border-t border-borda">
                    <td className="px-3 py-2 font-medium">
                      {rotuloObra(obrasPorId, alocacao.obraId)}
                    </td>
                    <td className="px-3 py-2">
                      {formatarDataIso(alocacao.dataInicio)} →{" "}
                      {alocacao.dataFim
                        ? formatarDataIso(alocacao.dataFim)
                        : "em andamento"}
                    </td>
                    <td className="px-3 py-2">
                      {formatarDataIso(alocacao.dataPrevistaDevolucao)}
                    </td>
                    <td className="px-3 py-2">
                      <Badge tom={situacao.tom}>{situacao.rotulo}</Badge>
                    </td>
                    <td className="px-3 py-2 text-texto-suave">
                      {[alocacao.observacao, alocacao.observacaoDevolucao]
                        .filter(Boolean)
                        .join(" · ") || "—"}
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}
      <div className="flex justify-end pt-4">
        <Button variante="secundario" onClick={onFechar}>
          Fechar
        </Button>
      </div>
    </Modal>
  );
}
