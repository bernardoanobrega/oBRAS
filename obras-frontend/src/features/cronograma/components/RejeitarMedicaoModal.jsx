import { useEffect, useState } from 'react';
import Modal from '../../../shared/components/ui/Modal.jsx';
import TextArea from '../../../shared/components/ui/TextArea.jsx';
import { useEnvioFormulario } from '../../../shared/hooks/useEnvioFormulario.js';
import { rejeitarMedicao } from '../api/cronogramaApi.js';
import { formatarQuantidade } from '../utils/cronograma.js';
import RodapeFormulario from './RodapeFormulario.jsx';

/** UC09 (RF-29): o Gestor da Obra rejeita a medição informando o motivo. */
export default function RejeitarMedicaoModal({ obraId, medicao, onFechar, onRejeitada }) {
  const [motivo, setMotivo] = useState('');
  const { erros, erroGeral, enviando, enviar, limpar } = useEnvioFormulario();

  useEffect(() => {
    if (!medicao) return;
    setMotivo('');
    limpar();
  }, [medicao, limpar]);

  async function aoEnviar(e) {
    e.preventDefault();
    const sucesso = await enviar(() =>
      rejeitarMedicao(obraId, medicao.id, { motivo: motivo.trim() }),
    );
    if (sucesso) onRejeitada();
  }

  return (
    <Modal aberto={medicao != null} onFechar={onFechar} titulo="Rejeitar medição">
      {medicao && (
        <form onSubmit={aoEnviar} className="space-y-3">
          <div className="rounded-lg bg-superficie-alta/60 p-3 text-sm">
            <p className="font-medium text-texto">{medicao.descricaoServico}</p>
            <p className="text-texto-suave">
              {formatarQuantidade(medicao.quantidadeExecutada, medicao.unidade)} ·{' '}
              {medicao.faseCodigo} — {medicao.faseNome}
            </p>
          </div>
          <TextArea
            label="Motivo da rejeição"
            name="motivo"
            rows={3}
            value={motivo}
            onChange={(e) => setMotivo(e.target.value)}
            erro={erros.motivo}
            maxLength={500}
            required
          />
          <RodapeFormulario
            erroGeral={erroGeral}
            enviando={enviando}
            onCancelar={onFechar}
            rotuloEnviar="Rejeitar medição"
          />
        </form>
      )}
    </Modal>
  );
}
