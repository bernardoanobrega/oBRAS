import { useEffect, useState } from "react";
import Button from "../../../shared/components/ui/Button.jsx";
import Input from "../../../shared/components/ui/Input.jsx";
import Modal from "../../../shared/components/ui/Modal.jsx";
import { formatarDataIso } from "../../../shared/utils/formatadores.js";
import { useEnvioFormulario } from "../../../shared/hooks/useEnvioFormulario.js";
import { prorrogarAlocacao } from "../api/equipamentosApi.js";
import {
  diaSeguinteIso,
  paraCorpoProrrogacao,
  validarProrrogacao,
} from "../utils/equipamentos.js";

export default function ProrrogarAlocacaoModal({
  aberto,
  obraId,
  alocacao,
  onFechar,
  onProrrogado,
}) {
  const [novaData, setNovaData] = useState("");
  const [errosLocais, setErrosLocais] = useState({});
  const { erros, erroGeral, enviando, enviar, limpar } = useEnvioFormulario();

  useEffect(() => {
    if (aberto) {
      setNovaData("");
      setErrosLocais({});
      limpar();
    }
  }, [aberto, limpar]);

  async function aoEnviar(e) {
    e.preventDefault();
    const invalidos = validarProrrogacao(
      novaData,
      alocacao?.dataPrevistaDevolucao,
    );
    setErrosLocais(invalidos);
    if (Object.keys(invalidos).length > 0) return;

    const prorrogou = await enviar(() =>
      prorrogarAlocacao(obraId, alocacao.id, paraCorpoProrrogacao(novaData)),
    );
    if (prorrogou) onProrrogado();
  }

  const erroData = errosLocais.novaDataPrevista ?? erros.novaDataPrevista;

  return (
    <Modal
      aberto={aberto}
      onFechar={onFechar}
      titulo={`Prorrogar ${alocacao?.codigoPatrimonio ?? "alocação"}`}
    >
      <form onSubmit={aoEnviar} noValidate className="space-y-3">
        <p className="text-sm text-texto-suave">
          Devolução prevista atual:{" "}
          {formatarDataIso(alocacao?.dataPrevistaDevolucao)}
        </p>
        <Input
          label="Nova data prevista"
          name="novaDataPrevista"
          type="date"
          min={
            alocacao
              ? diaSeguinteIso(alocacao.dataPrevistaDevolucao)
              : undefined
          }
          value={novaData}
          onChange={(e) => setNovaData(e.target.value)}
          erro={erroData}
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
            {enviando ? "Salvando..." : "Prorrogar"}
          </Button>
        </div>
      </form>
    </Modal>
  );
}
