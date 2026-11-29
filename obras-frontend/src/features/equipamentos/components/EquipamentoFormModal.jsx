import { useEffect, useState } from "react";
import Button from "../../../shared/components/ui/Button.jsx";
import Input from "../../../shared/components/ui/Input.jsx";
import Modal from "../../../shared/components/ui/Modal.jsx";
import Select from "../../../shared/components/ui/Select.jsx";
import { useEnvioFormulario } from "../../../shared/hooks/useEnvioFormulario.js";
import {
  cadastrarEquipamento,
  editarEquipamento,
} from "../api/equipamentosApi.js";
import {
  TIPOS,
  formularioEquipamentoInicial,
  paraCorpoEdicaoEquipamento,
  paraCorpoEquipamento,
  validarEquipamento,
} from "../utils/equipamentos.js";

/** Campos do formulário. Na edição o código de patrimônio não muda. */
export function EquipamentoFormulario({
  form,
  onMudar,
  erros = {},
  erroGeral = null,
  edicao = false,
}) {
  return (
    <>
      <Input
        label="Código de patrimônio"
        name="codigoPatrimonio"
        value={form.codigoPatrimonio}
        onChange={onMudar("codigoPatrimonio")}
        erro={erros.codigoPatrimonio}
        disabled={edicao}
        maxLength={50}
      />
      <Input
        label="Descrição"
        name="descricao"
        value={form.descricao}
        onChange={onMudar("descricao")}
        erro={erros.descricao}
        maxLength={300}
      />
      <Select
        label="Tipo"
        name="tipo"
        opcoes={TIPOS}
        value={form.tipo}
        onChange={onMudar("tipo")}
        erro={erros.tipo}
      />
      {erroGeral && (
        <p
          role="alert"
          className="rounded bg-perigo-fundo p-2 text-sm text-perigo"
        >
          {erroGeral}
        </p>
      )}
    </>
  );
}

/** equipamento nulo => cadastro; preenchido => edição de descrição e tipo. */
export default function EquipamentoFormModal({
  aberto,
  equipamento,
  onFechar,
  onSalvo,
}) {
  const edicao = !!equipamento;
  const [form, setForm] = useState(formularioEquipamentoInicial(null));
  const [errosLocais, setErrosLocais] = useState({});
  const { erros, erroGeral, enviando, enviar, limpar } = useEnvioFormulario();

  useEffect(() => {
    if (aberto) {
      setForm(formularioEquipamentoInicial(equipamento));
      setErrosLocais({});
      limpar();
    }
  }, [aberto, equipamento, limpar]);

  const mudar = (campo) => (e) =>
    setForm((f) => ({ ...f, [campo]: e.target.value }));

  async function aoEnviar(e) {
    e.preventDefault();
    const invalidos = validarEquipamento(form, { edicao });
    setErrosLocais(invalidos);
    if (Object.keys(invalidos).length > 0) return;

    const salvou = await enviar(() =>
      edicao
        ? editarEquipamento(equipamento.id, paraCorpoEdicaoEquipamento(form))
        : cadastrarEquipamento(paraCorpoEquipamento(form)),
    );
    if (salvou) onSalvo();
  }

  return (
    <Modal
      aberto={aberto}
      onFechar={onFechar}
      titulo={edicao ? "Editar equipamento" : "Novo equipamento"}
    >
      <form onSubmit={aoEnviar} noValidate className="space-y-3">
        <EquipamentoFormulario
          form={form}
          onMudar={mudar}
          erros={{ ...errosLocais, ...erros }}
          erroGeral={erroGeral}
          edicao={edicao}
        />
        <div className="flex justify-end gap-2 pt-2">
          <Button variante="secundario" onClick={onFechar}>
            Cancelar
          </Button>
          <Button type="submit" disabled={enviando}>
            {enviando ? "Salvando..." : "Salvar"}
          </Button>
        </div>
      </form>
    </Modal>
  );
}
