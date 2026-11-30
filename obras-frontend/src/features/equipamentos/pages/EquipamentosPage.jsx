import { useEffect, useState } from "react";
import { Plus, Wrench } from "lucide-react";
import Can from "../../../shared/auth/Can.jsx";
import Button from "../../../shared/components/ui/Button.jsx";
import Input from "../../../shared/components/ui/Input.jsx";
import Select from "../../../shared/components/ui/Select.jsx";
import Spinner from "../../../shared/components/ui/Spinner.jsx";
import EmptyState from "../../../shared/components/feedback/EmptyState.jsx";
import ErrorState from "../../../shared/components/feedback/ErrorState.jsx";
import { useConfirmar } from "../../../shared/components/feedback/Confirmacao.jsx";
import { mensagemErro } from "../../../shared/api/http.js";
import {
  desativarEquipamento,
  reativarEquipamento,
} from "../api/equipamentosApi.js";
import { useEquipamentos } from "../api/useEquipamentos.js";
import EquipamentoFormModal from "../components/EquipamentoFormModal.jsx";
import HistoricoEquipamentoModal from "../components/HistoricoEquipamentoModal.jsx";
import StatusEquipamentoBadge from "../components/StatusEquipamentoBadge.jsx";
import {
  STATUS,
  TAMANHO_PAGINA,
  TIPOS,
  rotuloTipo,
} from "../utils/equipamentos.js";

const MODULO = "MAQUINAS_EQUIPAMENTOS";
const ESPERA_DIGITACAO_MS = 300;
const OPCOES_STATUS = { "": "Todos os status", ...STATUS };
const OPCOES_TIPO = { "": "Todos os tipos", ...TIPOS };
const BOTAO_ACAO = "px-3 text-xs md:min-h-[30px]";

/** Cadastro global de equipamentos: filtros, paginação, edição, desativação e histórico. */
export default function EquipamentosPage() {
  const [status, setStatus] = useState("");
  const [tipo, setTipo] = useState("");
  const [buscaDigitada, setBuscaDigitada] = useState("");
  const [busca, setBusca] = useState("");
  const [numeroPagina, setNumeroPagina] = useState(0);
  const [form, setForm] = useState({ aberto: false, equipamento: null });
  const [historico, setHistorico] = useState(null);
  const [erroAcao, setErroAcao] = useState(null);
  const confirmar = useConfirmar();

  const { resultado, carregando, erro, recarregar } = useEquipamentos({
    status,
    tipo,
    busca,
    page: numeroPagina,
    size: TAMANHO_PAGINA,
  });

  useEffect(() => {
    const espera = setTimeout(() => {
      setBusca(buscaDigitada.trim());
      setNumeroPagina(0);
    }, ESPERA_DIGITACAO_MS);
    return () => clearTimeout(espera);
  }, [buscaDigitada]);

  const filtrar = (definir) => (e) => {
    definir(e.target.value);
    setNumeroPagina(0);
  };

  // confirmacao: pedido do ConfirmDialog ({ titulo, mensagem, ... }); sem ele, segue direto
  async function alterarSituacao(equipamento, acao, confirmacao) {
    if (confirmacao && !(await confirmar(confirmacao))) return;
    setErroAcao(null);
    try {
      await acao(equipamento.id);
      recarregar();
    } catch (e) {
      setErroAcao(mensagemErro(e));
    }
  }

  const equipamentos = resultado?.content ?? [];
  const totalPaginas = resultado?.totalPages ?? 0;

  return (
    <div>
      <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
        <div className="flex items-center gap-2.5">
          <Wrench className="h-6 w-6 text-brand" aria-hidden="true" />
          <h2 className="text-xl font-semibold">Catálogo de Equipamentos</h2>
        </div>
        <Can modulo={MODULO} acao="CRIAR">
          <Button onClick={() => setForm({ aberto: true, equipamento: null })}>
            <Plus className="h-4 w-4" aria-hidden="true" />
            Novo Equipamento
          </Button>
        </Can>
      </div>

      <div className="mb-4 rounded-xl border border-borda bg-superficie p-4">
        <div className="grid gap-3 md:grid-cols-3">
          <Input
            label="Buscar"
            name="busca"
            value={buscaDigitada}
            onChange={(e) => setBuscaDigitada(e.target.value)}
            placeholder="Código ou descrição"
          />
          <Select
            label="Status"
            name="status"
            opcoes={OPCOES_STATUS}
            value={status}
            onChange={filtrar(setStatus)}
          />
          <Select
            label="Tipo"
            name="tipo"
            opcoes={OPCOES_TIPO}
            value={tipo}
            onChange={filtrar(setTipo)}
          />
        </div>
      </div>

      {erroAcao && (
        <p
          role="alert"
          className="mb-3 rounded-lg bg-perigo-fundo p-3 text-sm text-perigo"
        >
          {erroAcao}
        </p>
      )}
      {erro && <ErrorState mensagem={erro} onTentarNovamente={recarregar} />}
      {!erro && !resultado && carregando && <Spinner className="mt-10" />}
      {resultado && equipamentos.length === 0 && (
        <EmptyState mensagem="Nenhum equipamento encontrado." />
      )}

      {equipamentos.length > 0 && (
        <div className="overflow-x-auto rounded-xl border border-borda bg-superficie">
          <table className="w-full text-sm">
            <thead className="bg-superficie-alta text-left text-xs uppercase tracking-wider text-texto-suave">
              <tr>
                <th className="px-4 py-3">Código</th>
                <th className="px-4 py-3">Descrição</th>
                <th className="px-4 py-3">Tipo</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3 text-right">Ações</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-borda">
              {equipamentos.map((e) => (
                <tr
                  key={e.id}
                  className="transition-colors hover:bg-superficie-alta/40"
                >
                  <td className="px-4 py-2.5 font-mono text-xs font-medium text-texto-suave">
                    {e.codigoPatrimonio}
                  </td>
                  <td className="px-4 py-2.5 font-medium">{e.descricao}</td>
                  <td className="px-4 py-2.5">{rotuloTipo(e.tipo)}</td>
                  <td className="px-4 py-2.5">
                    <StatusEquipamentoBadge status={e.status} />
                  </td>
                  <td className="px-4 py-2.5">
                    <div className="flex flex-wrap justify-end gap-2">
                      <Button
                        variante="secundario"
                        className={BOTAO_ACAO}
                        onClick={() => setHistorico(e)}
                      >
                        Histórico
                      </Button>
                      <Can modulo={MODULO} acao="EDITAR">
                        {e.status !== "INATIVO" && (
                          <Button
                            variante="secundario"
                            className={BOTAO_ACAO}
                            onClick={() =>
                              setForm({ aberto: true, equipamento: e })
                            }
                          >
                            Editar
                          </Button>
                        )}
                        {e.status === "INATIVO" && (
                          <Button
                            variante="secundario"
                            className={BOTAO_ACAO}
                            onClick={() =>
                              alterarSituacao(e, reativarEquipamento)
                            }
                          >
                            Reativar
                          </Button>
                        )}
                      </Can>
                      <Can modulo={MODULO} acao="EXCLUIR">
                        {e.status === "DISPONIVEL" && (
                          <Button
                            variante="perigo"
                            className={BOTAO_ACAO}
                            onClick={() =>
                              alterarSituacao(e, desativarEquipamento, {
                                titulo: "Desativar equipamento?",
                                mensagem:
                                  `${e.codigoPatrimonio} não poderá ser alocado, ` +
                                  "mas o histórico é mantido.",
                                textoConfirmar: "Desativar equipamento",
                                perigo: true,
                              })
                            }
                          >
                            Desativar
                          </Button>
                        )}
                      </Can>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {totalPaginas > 1 && (
        <nav
          aria-label="Paginação"
          className="mt-4 flex items-center justify-between gap-3"
        >
          <Button
            variante="secundario"
            disabled={resultado.number === 0}
            onClick={() => setNumeroPagina((n) => n - 1)}
          >
            Anterior
          </Button>
          <span className="text-sm text-texto-suave">
            Página {resultado.number + 1} de {totalPaginas} ·{" "}
            {resultado.totalElements} equipamentos
          </span>
          <Button
            variante="secundario"
            disabled={resultado.number + 1 >= totalPaginas}
            onClick={() => setNumeroPagina((n) => n + 1)}
          >
            Próxima
          </Button>
        </nav>
      )}

      <EquipamentoFormModal
        aberto={form.aberto}
        equipamento={form.equipamento}
        onFechar={() => setForm({ aberto: false, equipamento: null })}
        onSalvo={() => {
          setForm({ aberto: false, equipamento: null });
          recarregar();
        }}
      />
      <HistoricoEquipamentoModal
        aberto={!!historico}
        equipamento={historico}
        onFechar={() => setHistorico(null)}
      />
    </div>
  );
}