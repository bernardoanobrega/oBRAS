import { useEffect, useState } from 'react';
import Modal from '../../../shared/components/ui/Modal.jsx';
import Input from '../../../shared/components/ui/Input.jsx';
import InputNumero from '../../../shared/components/ui/InputNumero.jsx';
import Select from '../../../shared/components/ui/Select.jsx';
import TextArea from '../../../shared/components/ui/TextArea.jsx';
import { useEnvioFormulario } from '../../../shared/hooks/useEnvioFormulario.js';
import { opcoesUnidade } from '../../../shared/utils/unidades.js';
import { aferirMedicao } from '../api/cronogramaApi.js';
import { hojeIso, paraDecimal, podeAferirMedicao } from '../utils/cronograma.js';
import RodapeFormulario from './RodapeFormulario.jsx';

const formularioVazio = (faseId) => ({
  faseId: faseId == null ? '' : String(faseId),
  descricaoServico: '',
  unidade: '',
  quantidadeExecutada: '',
  dataAfericao: hojeIso(),
  observacao: '',
});

/** UC08: o Mestre de Obras afere as quantidades de um serviço executado; a medição vai para validação. */
export default function MedicaoFormModal({
  aberto,
  obraId,
  fases,
  faseInicialId,
  onFechar,
  onSalvo,
}) {
  const [form, setForm] = useState(formularioVazio(null));
  const { erros, erroGeral, enviando, enviar, limpar } = useEnvioFormulario();
  const fasesAferiveis = fases.filter(podeAferirMedicao);
  const primeiraFaseId = fasesAferiveis[0]?.id ?? null;

  useEffect(() => {
    if (!aberto) return;
    setForm(formularioVazio(faseInicialId ?? primeiraFaseId));
    limpar();
  }, [aberto, faseInicialId, primeiraFaseId, limpar]);

  const mudar = (campo) => (e) => setForm((atual) => ({ ...atual, [campo]: e.target.value }));

  async function aoEnviar(e) {
    e.preventDefault();
    const dto = {
      descricaoServico: form.descricaoServico.trim(),
      unidade: form.unidade,
      quantidadeExecutada: paraDecimal(form.quantidadeExecutada),
      dataAfericao: form.dataAfericao || null,
      observacao: form.observacao.trim() || null,
    };
    const sucesso = await enviar(() => aferirMedicao(obraId, Number(form.faseId), dto));
    if (sucesso) onSalvo();
  }

  const opcoesFase = Object.fromEntries(
    fasesAferiveis.map((fase) => [String(fase.id), `${fase.codigo} — ${fase.nome}`]),
  );

  return (
    <Modal aberto={aberto} onFechar={onFechar} titulo="Registrar medição" largura="max-w-xl">
      <form onSubmit={aoEnviar} className="space-y-3">
        <p className="text-sm text-texto-suave">
          A medição fica aguardando validação até o Gestor da Obra aprovar ou rejeitar.
        </p>
        <Select
          label="Fase"
          name="faseId"
          opcoes={opcoesFase}
          value={form.faseId}
          onChange={mudar('faseId')}
          required
        />
        <Input
          label="Serviço executado"
          name="descricaoServico"
          placeholder="Ex.: alvenaria de vedação do 2º pavimento"
          value={form.descricaoServico}
          onChange={mudar('descricaoServico')}
          erro={erros.descricaoServico}
          maxLength={200}
          required
        />
        <div className="grid gap-3 md:grid-cols-3">
          <InputNumero
            label="Quantidade"
            name="quantidadeExecutada"
            casasDecimais={3}
            valor={form.quantidadeExecutada}
            onChange={(valor) => setForm((atual) => ({ ...atual, quantidadeExecutada: valor }))}
            erro={erros.quantidadeExecutada}
            required
          />
          <Select
            label="Unidade"
            name="unidade"
            opcoes={opcoesUnidade(form.unidade)}
            value={form.unidade}
            onChange={mudar('unidade')}
            erro={erros.unidade}
            required
          />
          <Input
            label="Data da aferição"
            name="dataAfericao"
            type="date"
            max={hojeIso()}
            value={form.dataAfericao}
            onChange={mudar('dataAfericao')}
            erro={erros.dataAfericao}
            required
          />
        </div>
        <TextArea
          label="Observação (opcional)"
          name="observacao"
          rows={2}
          value={form.observacao}
          onChange={mudar('observacao')}
          erro={erros.observacao}
          maxLength={500}
        />
        <RodapeFormulario
          erroGeral={erroGeral}
          enviando={enviando}
          bloqueado={!form.faseId}
          onCancelar={onFechar}
          rotuloEnviar="Registrar medição"
        />
      </form>
    </Modal>
  );
}
