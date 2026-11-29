import { useEffect, useState } from 'react';
import Modal from '../../../shared/components/ui/Modal.jsx';
import Select from '../../../shared/components/ui/Select.jsx';
import { useEnvioFormulario } from '../../../shared/hooks/useEnvioFormulario.js';
import { criarCronograma } from '../api/cronogramaApi.js';
import RodapeFormulario from './RodapeFormulario.jsx';

export default function NovoCronogramaModal({
  aberto,
  obraIdFixo = null,
  obras = [],
  onFechar,
  onCriado,
}) {
  const [obraId, setObraId] = useState('');
  const { erroGeral, enviando, enviar, limpar } = useEnvioFormulario();
  // Valor primitivo: a lista de obras é recriada a cada render da página e reiniciaria o formulário.
  const primeiraObraId = obras[0]?.id ?? '';

  useEffect(() => {
    if (aberto) {
      setObraId(obraIdFixo ?? primeiraObraId);
      limpar();
    }
  }, [aberto, obraIdFixo, primeiraObraId, limpar]);

  const semObraDisponivel = obraIdFixo == null && obras.length === 0;

  async function aoEnviar(e) {
    e.preventDefault();
    const sucesso = await enviar(() => criarCronograma(obraId));
    if (sucesso) onCriado(Number(obraId));
  }

  return (
    <Modal aberto={aberto} onFechar={onFechar} titulo="Novo cronograma">
      <form onSubmit={aoEnviar} className="space-y-3">
        {obraIdFixo == null ? (
          semObraDisponivel ? (
            <p className="rounded-lg bg-superficie-alta p-3 text-sm text-texto-suave">
              Todas as suas obras já têm cronograma.
            </p>
          ) : (
            <Select
              label="Obra"
              name="obraId"
              opcoes={Object.fromEntries(obras.map((obra) => [obra.id, obra.nome]))}
              value={obraId}
              onChange={(e) => setObraId(e.target.value)}
              required
            />
          )
        ) : (
          <p className="text-sm text-texto-suave">
            O cronograma é criado vazio. Depois, adicione as fases da obra.
          </p>
        )}
        <RodapeFormulario
          erroGeral={erroGeral}
          enviando={enviando}
          onCancelar={onFechar}
          rotuloEnviar="Criar cronograma"
          bloqueado={semObraDisponivel}
        />
      </form>
    </Modal>
  );
}
