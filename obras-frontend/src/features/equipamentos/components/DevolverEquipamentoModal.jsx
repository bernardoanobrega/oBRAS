import { useEffect, useState } from "react";
import Button from "../../../shared/components/ui/Button.jsx";
import Modal from "../../../shared/components/ui/Modal.jsx";
import TextArea from "../../../shared/components/ui/TextArea.jsx";
import { useEnvioFormulario } from "../../../shared/hooks/useEnvioFormulario.js";
import { devolverEquipamento } from "../api/equipamentosApi.js";
import { paraCorpoDevolucao } from "../utils/equipamentos.js";

export default function DevolverEquipamentoModal({
  aberto,
  obraId,
  alocacao,
  onFechar,
  onDevolvido,
}) {
  const [observacao, setObservacao] = useState("");
  const { erros, erroGeral, enviando, enviar, limpar } = useEnvioFormulario();

  useEffect(() => {
    if (aberto) {
      setObservacao("");
      limpar();
    }
  }, [aberto, limpar]);

  async function aoEnviar(e) {
    e.preventDefault();
    const devolveu = await enviar(() =>
      devolverEquipamento(
        obraId,
        alocacao.equipamentoId,
        paraCorpoDevolucao(observacao),
      ),
    );
    if (devolveu) onDevolvido();
  }

  return (
    <Modal
      aberto={aberto}
      onFechar={onFechar}
      titulo={`Devolver ${alocacao?.codigoPatrimonio ?? "equipamento"}`}
    >
      <form onSubmit={aoEnviar} noValidate className="space-y-3">
        <p className="text-sm text-texto-suave">
          O equipamento volta a ficar disponível para alocação.
        </p>
        <TextArea
          label="Observação da devolução (opcional)"
          name="observacao"
          value={observacao}
          onChange={(e) => setObservacao(e.target.value)}
          erro={erros.observacao}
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
            {enviando ? "Devolvendo..." : "Devolver"}
          </Button>
        </div>
      </form>
    </Modal>
  );
}
