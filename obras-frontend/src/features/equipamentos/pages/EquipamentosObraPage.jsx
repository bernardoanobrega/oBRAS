import { useMemo, useState } from "react";
import { useParams } from "react-router-dom";
import Can from "../../../shared/auth/Can.jsx";
import Badge from "../../../shared/components/ui/Badge.jsx";
import Button from "../../../shared/components/ui/Button.jsx";
import Spinner from "../../../shared/components/ui/Spinner.jsx";
import EmptyState from "../../../shared/components/feedback/EmptyState.jsx";
import ErrorState from "../../../shared/components/feedback/ErrorState.jsx";
import { formatarDataIso } from "../../../shared/utils/formatadores.js";
import { useAlocacoesDaObra } from "../api/useAlocacoesDaObra.js";
import AlocarEquipamentoModal from "../components/AlocarEquipamentoModal.jsx";
import DevolverEquipamentoModal from "../components/DevolverEquipamentoModal.jsx";
import ProrrogarAlocacaoModal from "../components/ProrrogarAlocacaoModal.jsx";
import TransferirEquipamentoModal from "../components/TransferirEquipamentoModal.jsx";
import {
  contarAtrasadas,
  indexarPor,
  rotuloResponsavel,
  situacaoDaAlocacao,
} from "../utils/equipamentos.js";

const MODULO = "MAQUINAS_EQUIPAMENTOS";

/** Equipamentos alocados na obra, com alerta de atraso e as ações de cada alocação. */
export default function EquipamentosObraPage() {
  const { obraId } = useParams();
  const { alocacoes, equipe, carregando, erro, recarregar } =
    useAlocacoesDaObra(obraId);
  const [alocando, setAlocando] = useState(false);
  const [acao, setAcao] = useState(null); // { tipo: 'devolver' | 'transferir' | 'prorrogar', alocacao }

  const equipePorId = useMemo(() => indexarPor(equipe, "usuarioId"), [equipe]);
  const atrasadas = contarAtrasadas(alocacoes ?? []);

  const fecharAcao = () => setAcao(null);
  const concluir = () => {
    setAcao(null);
    setAlocando(false);
    recarregar();
  };

  return (
    <div>
      <div className="mb-4 flex items-center justify-between gap-3">
        <h2 className="text-xl font-semibold">Equipamentos da obra</h2>
        <Can modulo={MODULO} acao="CRIAR" obraId={obraId}>
          <Button onClick={() => setAlocando(true)}>Alocar equipamento</Button>
        </Can>
      </div>

      {atrasadas > 0 && (
        <p
          role="alert"
          className="mb-4 rounded-lg bg-perigo-fundo p-3 text-sm text-perigo"
        >
          {atrasadas === 1
            ? "1 equipamento está com a devolução em atraso."
            : `${atrasadas} equipamentos estão com a devolução em atraso.`}
        </p>
      )}

      {erro && <ErrorState mensagem={erro} onTentarNovamente={recarregar} />}
      {!erro && !alocacoes && carregando && <Spinner className="mt-10" />}
      {alocacoes && alocacoes.length === 0 && (
        <EmptyState mensagem="Nenhum equipamento alocado nesta obra." />
      )}

      {alocacoes && alocacoes.length > 0 && (
        <div className="overflow-x-auto rounded-xl border border-borda bg-superficie">
          <table className="w-full text-sm">
            <thead className="bg-superficie-alta text-left text-texto-suave">
              <tr>
                <th className="px-4 py-3">Equipamento</th>
                <th className="px-4 py-3">Responsável</th>
                <th className="px-4 py-3">Início</th>
                <th className="px-4 py-3">Devolução prevista</th>
                <th className="px-4 py-3">Observação</th>
                <th className="px-4 py-3 text-right">Ações</th>
              </tr>
            </thead>
            <tbody>
              {alocacoes.map((a) => {
                const situacao = situacaoDaAlocacao(a);
                return (
                  <tr key={a.id} className="border-t border-borda">
                    <td className="px-4 py-3 font-medium">
                      {a.codigoPatrimonio}
                    </td>
                    <td className="px-4 py-3">
                      {rotuloResponsavel(equipePorId, a.responsavelId)}
                    </td>
                    <td className="px-4 py-3">
                      {formatarDataIso(a.dataInicio)}
                    </td>
                    <td className="px-4 py-3">
                      <span className="mr-2">
                        {formatarDataIso(a.dataPrevistaDevolucao)}
                      </span>
                      <Badge tom={situacao.tom}>{situacao.rotulo}</Badge>
                    </td>
                    <td className="px-4 py-3 text-texto-suave">
                      {a.observacao ?? "—"}
                    </td>
                    <td className="px-4 py-3">
                      <div className="flex flex-wrap justify-end gap-2">
                        <Can modulo={MODULO} acao="EDITAR" obraId={obraId}>
                          <Button
                            variante="secundario"
                            onClick={() =>
                              setAcao({ tipo: "devolver", alocacao: a })
                            }
                          >
                            Devolver
                          </Button>
                          <Button
                            variante="secundario"
                            onClick={() =>
                              setAcao({ tipo: "transferir", alocacao: a })
                            }
                          >
                            Transferir
                          </Button>
                          <Button
                            variante="secundario"
                            onClick={() =>
                              setAcao({ tipo: "prorrogar", alocacao: a })
                            }
                          >
                            Prorrogar
                          </Button>
                        </Can>
                      </div>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}

      <AlocarEquipamentoModal
        aberto={alocando}
        obraId={obraId}
        membros={equipe}
        onFechar={() => setAlocando(false)}
        onAlocado={concluir}
      />
      <DevolverEquipamentoModal
        aberto={acao?.tipo === "devolver"}
        obraId={obraId}
        alocacao={acao?.alocacao}
        onFechar={fecharAcao}
        onDevolvido={concluir}
      />
      <TransferirEquipamentoModal
        aberto={acao?.tipo === "transferir"}
        obraId={obraId}
        alocacao={acao?.alocacao}
        onFechar={fecharAcao}
        onTransferido={concluir}
      />
      <ProrrogarAlocacaoModal
        aberto={acao?.tipo === "prorrogar"}
        obraId={obraId}
        alocacao={acao?.alocacao}
        onFechar={fecharAcao}
        onProrrogado={concluir}
      />
    </div>
  );
}
