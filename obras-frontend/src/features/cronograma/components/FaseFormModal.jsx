import { useEffect, useState } from 'react';
import Modal from '../../../shared/components/ui/Modal.jsx';
import Input from '../../../shared/components/ui/Input.jsx';
import InputNumero from '../../../shared/components/ui/InputNumero.jsx';
import TextArea from '../../../shared/components/ui/TextArea.jsx';
import { useEnvioFormulario } from '../../../shared/hooks/useEnvioFormulario.js';
import { adicionarFase } from '../api/cronogramaApi.js';
import RodapeFormulario from './RodapeFormulario.jsx';

const FORMULARIO_VAZIO = {
  nome: '',
  descricao: '',
  ordem: '',
  inicioPrevisto: '',
  fimPrevisto: '',
};

/**
 * Formulário de cadastro de fase
 */
export default function FaseFormModal({ aberto, obraId, ordemSugerida, onFechar, onSalvo }) {
  const [form, setForm] = useState(FORMULARIO_VAZIO);
  const { erros, erroGeral, enviando, enviar, limpar } = useEnvioFormulario();

  useEffect(() => {
    if (aberto) {
      setForm({ ...FORMULARIO_VAZIO, ordem: String(ordemSugerida) });
      limpar();
    }
  }, [aberto, ordemSugerida, limpar]);

  const mudar = (campo) => (e) => setForm((f) => ({ ...f, [campo]: e.target.value }));

  async function aoEnviar(e) {
    e.preventDefault();
    const dto = {
      nome: form.nome,
      descricao: form.descricao.trim() || null,
      ordem: form.ordem === '' ? null : Number(form.ordem),
      inicioPrevisto: form.inicioPrevisto || null,
      fimPrevisto: form.fimPrevisto || null,
    };
    const sucesso = await enviar(() => adicionarFase(obraId, dto));
    if (sucesso) onSalvo();
  }

  return (
    <Modal aberto={aberto} onFechar={onFechar} titulo="Nova fase">
      <form onSubmit={aoEnviar} className="space-y-3">
        <Input
          label="Nome"
          name="nome"
          value={form.nome}
          onChange={mudar('nome')}
          erro={erros.nome}
          maxLength={150}
          required
        />
        <TextArea
          label="Descrição (opcional)"
          name="descricao"
          value={form.descricao}
          onChange={mudar('descricao')}
          erro={erros.descricao}
          maxLength={500}
        />
        <div className="grid gap-3 md:grid-cols-3">
          <InputNumero
            label="Ordem"
            name="ordem"
            casasDecimais={0}
            valor={form.ordem}
            onChange={(valor) => setForm((f) => ({ ...f, ordem: valor }))}
            erro={erros.ordem}
            required
          />
          <Input
            label="Início previsto"
            name="inicioPrevisto"
            type="date"
            value={form.inicioPrevisto}
            onChange={mudar('inicioPrevisto')}
            erro={erros.inicioPrevisto}
            required
          />
          <Input
            label="Fim previsto"
            name="fimPrevisto"
            type="date"
            value={form.fimPrevisto}
            onChange={mudar('fimPrevisto')}
            erro={erros.fimPrevisto}
            required
          />
        </div>
        <RodapeFormulario erroGeral={erroGeral} enviando={enviando} onCancelar={onFechar} />
      </form>
    </Modal>
  );
}
