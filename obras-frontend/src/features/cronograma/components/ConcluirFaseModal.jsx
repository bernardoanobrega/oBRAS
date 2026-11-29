import { useEffect, useState } from 'react';
import Modal from '../../../shared/components/ui/Modal.jsx';
import Input from '../../../shared/components/ui/Input.jsx';
import { useEnvioFormulario } from '../../../shared/hooks/useEnvioFormulario.js';
import { concluirFase } from '../api/cronogramaApi.js';
import { hojeIso } from '../utils/cronograma.js';
import RodapeFormulario from './RodapeFormulario.jsx';

/** 
 * Conclusão da fase
 */
export default function ConcluirFaseModal({ aberto, obraId, fase, onFechar, onConcluida }) {
  const [data, setData] = useState('');
  const { erros, erroGeral, enviando, enviar, limpar } = useEnvioFormulario();

  useEffect(() => {
    if (aberto) {
      setData(hojeIso());
      limpar();
    }
  }, [aberto, limpar]);

  async function aoEnviar(e) {
    e.preventDefault();
    const sucesso = await enviar(() => concluirFase(obraId, fase.id, { dataConclusao: data || null }));
    if (sucesso) onConcluida();
  }

  return (
    <Modal aberto={aberto} onFechar={onFechar} titulo="Concluir fase">
      <form onSubmit={aoEnviar} className="space-y-3">
        {fase && (
          <p className="text-sm text-texto-suave">
            {fase.codigo} · {fase.nome}
          </p>
        )}
        <Input
          label="Data de conclusão"
          name="dataConclusao"
          type="date"
          value={data}
          onChange={(e) => setData(e.target.value)}
          erro={erros.dataConclusao}
          required
        />
        <RodapeFormulario
          erroGeral={erroGeral}
          enviando={enviando}
          onCancelar={onFechar}
          rotuloEnviar="Concluir fase"
        />
      </form>
    </Modal>
  );
}
