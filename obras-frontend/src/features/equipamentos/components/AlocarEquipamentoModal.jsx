import { useEffect, useState } from "react";
import Button from "../../../shared/components/ui/Button.jsx";
import Input from "../../../shared/components/ui/Input.jsx";
import Modal from "../../../shared/components/ui/Modal.jsx";
import Select from "../../../shared/components/ui/Select.jsx";
import TextArea from "../../../shared/components/ui/TextArea.jsx";
import { mensagemErro, requisicaoCancelada } from "../../../shared/api/http.js";
import { useEnvioFormulario } from "../../../shared/hooks/useEnvioFormulario.js";
import {
  alocarEquipamento,
  listarDisponiveisDaObra,
} from "../api/equipamentosApi.js";
import {
  TAMANHO_PAGINA,
  formularioAlocacaoInicial,
  hojeIso,
  opcoesDeEquipamentos,
  paraCorpoAlocacao,
  validarAlocacao,
} from "../utils/equipamentos.js";
import ResponsavelCampo from "./ResponsavelCampo.jsx";

const ESPERA_DIGITACAO_MS = 300;

/** Escolhe um equipamento disponível e o aloca na obra. membros: equipe da obra (pode ser vazia). */
export default function AlocarEquipamentoModal({
  aberto,
  obraId,
  membros,
  onFechar,
  onAlocado,
}) {
  const [form, setForm] = useState(formularioAlocacaoInicial());
  const [busca, setBusca] = useState("");
  const [disponiveis, setDisponiveis] = useState(null);
  const [erroLista, setErroLista] = useState(null);
  const [errosLocais, setErrosLocais] = useState({});
  const { erros, erroGeral, enviando, enviar, limpar } = useEnvioFormulario();

  useEffect(() => {
    if (aberto) {
      setForm(formularioAlocacaoInicial());
      setBusca("");
      setErrosLocais({});
      limpar();
    }
  }, [aberto, limpar]);

  useEffect(() => {
    if (!aberto) return undefined;
    const controle = new AbortController();
    const espera = setTimeout(
      () => {
        setErroLista(null);
        listarDisponiveisDaObra(
          obraId,
          { busca: busca.trim(), size: TAMANHO_PAGINA },
          controle.signal,
        )
          .then((pagina) => setDisponiveis(pagina.content))
          .catch((err) => {
            if (!requisicaoCancelada(err)) setErroLista(mensagemErro(err));
          });
      },
      busca ? ESPERA_DIGITACAO_MS : 0,
    );
    return () => {
      clearTimeout(espera);
      controle.abort();
    };
  }, [aberto, obraId, busca]);

  const mudar = (campo) => (e) =>
    setForm((f) => ({ ...f, [campo]: e.target.value }));

  async function aoEnviar(e) {
    e.preventDefault();
    const invalidos = validarAlocacao(form);
    setErrosLocais(invalidos);
    if (Object.keys(invalidos).length > 0) return;

    const alocou = await enviar(() =>
      alocarEquipamento(
        obraId,
        Number(form.equipamentoId),
        paraCorpoAlocacao(form),
      ),
    );
    if (alocou) onAlocado();
  }

  const todosErros = { ...errosLocais, ...erros };

  return (
    <Modal aberto={aberto} onFechar={onFechar} titulo="Alocar equipamento">
      <form onSubmit={aoEnviar} noValidate className="space-y-3">
        <Input
          label="Buscar equipamento disponível"
          name="busca"
          value={busca}
          onChange={(e) => setBusca(e.target.value)}
          placeholder="Código ou descrição"
        />
        <Select
          label="Equipamento"
          name="equipamentoId"
          opcoes={opcoesDeEquipamentos(disponiveis)}
          value={form.equipamentoId}
          onChange={mudar("equipamentoId")}
          erro={todosErros.equipamentoId}
        />
        {erroLista && (
          <p role="alert" className="text-xs text-perigo">
            {erroLista}
          </p>
        )}
        <ResponsavelCampo
          membros={membros}
          valor={form.responsavelId}
          onMudar={mudar("responsavelId")}
          erro={todosErros.responsavelId}
        />
        <Input
          label="Data prevista de devolução"
          name="dataPrevistaDevolucao"
          type="date"
          min={hojeIso()}
          value={form.dataPrevistaDevolucao}
          onChange={mudar("dataPrevistaDevolucao")}
          erro={todosErros.dataPrevistaDevolucao}
        />
        <TextArea
          label="Observação (opcional)"
          name="observacao"
          value={form.observacao}
          onChange={mudar("observacao")}
          erro={todosErros.observacao}
          maxLength={1000}
        />
        {erroGeral && (
          <p
            role="alert"
            className="rounded bg-perigo-fundo p-2 text-sm text-perigo"
          >
            {erroGeral}
          </p>
        )}
        <div className="flex justify-end gap-2 pt-2">
          <Button variante="secundario" onClick={onFechar}>
            Cancelar
          </Button>
          <Button type="submit" disabled={enviando}>
            {enviando ? "Alocando..." : "Alocar"}
          </Button>
        </div>
      </form>
    </Modal>
  );
}
