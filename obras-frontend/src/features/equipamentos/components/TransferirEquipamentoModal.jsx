import { useEffect, useState } from "react";
import Button from "../../../shared/components/ui/Button.jsx";
import Input from "../../../shared/components/ui/Input.jsx";
import Modal from "../../../shared/components/ui/Modal.jsx";
import Select from "../../../shared/components/ui/Select.jsx";
import TextArea from "../../../shared/components/ui/TextArea.jsx";
import { requisicaoCancelada } from "../../../shared/api/http.js";
import { useEnvioFormulario } from "../../../shared/hooks/useEnvioFormulario.js";
import {
  listarEquipeDaObra,
  listarObrasVisiveis,
  transferirEquipamento,
} from "../api/equipamentosApi.js";
import {
  formularioAlocacaoInicial,
  hojeIso,
  opcoesDeObras,
  paraCorpoTransferencia,
  validarTransferencia,
} from "../utils/equipamentos.js";
import ResponsavelCampo from "./ResponsavelCampo.jsx";

/** Move o equipamento da obra atual para outra obra. Exige permissão nas duas obras. */
export default function TransferirEquipamentoModal({
  aberto,
  obraId,
  alocacao,
  onFechar,
  onTransferido,
}) {
  const [form, setForm] = useState(formularioAlocacaoInicial());
  const [obras, setObras] = useState(null);
  const [membrosDestino, setMembrosDestino] = useState([]);
  const [errosLocais, setErrosLocais] = useState({});
  const { erros, erroGeral, enviando, enviar, limpar } = useEnvioFormulario();

  useEffect(() => {
    if (aberto) {
      setForm(formularioAlocacaoInicial());
      setMembrosDestino([]);
      setErrosLocais({});
      limpar();
    }
  }, [aberto, limpar]);

  useEffect(() => {
    if (!aberto) return undefined;
    const controle = new AbortController();
    listarObrasVisiveis(controle.signal)
      .then(setObras)
      .catch((err) => {
        if (!requisicaoCancelada(err)) setObras([]);
      });
    return () => controle.abort();
  }, [aberto]);

  useEffect(() => {
    const destino = Number(form.obraDestinoId);
    if (!aberto || !destino) {
      setMembrosDestino([]);
      return undefined;
    }
    const controle = new AbortController();
    listarEquipeDaObra(destino, controle.signal)
      .then(setMembrosDestino)
      .catch((err) => {
        if (!requisicaoCancelada(err)) setMembrosDestino([]);
      });
    return () => controle.abort();
  }, [aberto, form.obraDestinoId]);

  const mudar = (campo) => (e) =>
    setForm((f) => ({ ...f, [campo]: e.target.value, ...zerar(campo) }));
  // trocar a obra de destino limpa o responsável escolhido, que pertencia a outra equipe
  const zerar = (campo) =>
    campo === "obraDestinoId" ? { responsavelId: "0" } : {};

  async function aoEnviar(e) {
    e.preventDefault();
    const invalidos = validarTransferencia(form, obraId);
    setErrosLocais(invalidos);
    if (Object.keys(invalidos).length > 0) return;

    const transferiu = await enviar(() =>
      transferirEquipamento(
        obraId,
        alocacao.equipamentoId,
        paraCorpoTransferencia(form),
      ),
    );
    if (transferiu) onTransferido();
  }

  const todosErros = { ...errosLocais, ...erros };

  return (
    <Modal
      aberto={aberto}
      onFechar={onFechar}
      titulo={`Transferir ${alocacao?.codigoPatrimonio ?? "equipamento"}`}
    >
      <form onSubmit={aoEnviar} noValidate className="space-y-3">
        <Select
          label="Obra de destino"
          name="obraDestinoId"
          opcoes={opcoesDeObras(obras ?? [], obraId)}
          value={form.obraDestinoId}
          onChange={mudar("obraDestinoId")}
          erro={todosErros.obraDestinoId}
        />
        <ResponsavelCampo
          membros={membrosDestino}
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
            {enviando ? "Transferindo..." : "Transferir"}
          </Button>
        </div>
      </form>
    </Modal>
  );
}
