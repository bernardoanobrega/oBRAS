import { useCallback, useEffect, useState } from 'react';
import { CalendarDays, Plus } from 'lucide-react';
import Button from '../../../shared/components/ui/Button.jsx';
import Select from '../../../shared/components/ui/Select.jsx';
import Spinner from '../../../shared/components/ui/Spinner.jsx';
import EmptyState from '../../../shared/components/feedback/EmptyState.jsx';
import ErrorState from '../../../shared/components/feedback/ErrorState.jsx';
import { mensagemErro, requisicaoCancelada } from '../../../shared/api/http.js';
import { listarCronogramas, listarObras } from '../api/cronogramaApi.js';
import { rotuloObra, statusCronograma } from '../utils/cronograma.js';
import PainelCronograma from '../components/PainelCronograma.jsx';
import NovoCronogramaModal from '../components/NovoCronogramaModal.jsx';

/** 
 * Item "Cronograma" do menu lateral: escolhe a obra e mostra o cronograma dela
 */
export default function CronogramasPage() {
  const [cronogramas, setCronogramas] = useState(null);
  const [obras, setObras] = useState([]);
  const [obraSelecionada, setObraSelecionada] = useState(null);
  const [erro, setErro] = useState(null);
  const [criando, setCriando] = useState(false);

  const carregar = useCallback(async (signal) => {
    setErro(null);
    try {
      const [lista, obrasDoUsuario] = await Promise.all([
        listarCronogramas(signal),
        listarObras(signal),
      ]);
      setObras(obrasDoUsuario);
      setCronogramas(lista);
      setObraSelecionada((atual) => atual ?? lista[0]?.obraId ?? null);
    } catch (e) {
      if (!requisicaoCancelada(e)) setErro(mensagemErro(e));
    }
  }, []);

  useEffect(() => {
    const controle = new AbortController();
    carregar(controle.signal);
    return () => controle.abort();
  }, [carregar]);

  function aoCriar(obraId) {
    setCriando(false);
    setObraSelecionada(obraId);
    carregar();
  }

  const opcoesObra = Object.fromEntries(
    (cronogramas ?? []).map((c) => [
      c.obraId,
      `${rotuloObra(c.obraId, obras)} · ${statusCronograma(c.status).rotulo}`,
    ]),
  );
  const obrasSemCronograma = obras.filter(
    (obra) => !(cronogramas ?? []).some((c) => c.obraId === obra.id),
  );

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex items-center gap-2.5">
          <CalendarDays className="h-6 w-6 text-brand" aria-hidden="true" />
          <h2 className="text-xl font-semibold">Cronogramas</h2>
        </div>
        <div className="flex flex-wrap items-end gap-2">
          {cronogramas?.length > 0 && (
            <Select
              label="Obra"
              name="obra"
              className="w-64"
              opcoes={opcoesObra}
              value={obraSelecionada ?? ''}
              onChange={(e) => setObraSelecionada(Number(e.target.value))}
            />
          )}
          <Button onClick={() => setCriando(true)}>
            <Plus size={16} aria-hidden="true" /> Novo cronograma
          </Button>
        </div>
      </div>

      {erro && <ErrorState mensagem={erro} onTentarNovamente={() => carregar()} />}
      {!erro && !cronogramas && <Spinner className="mt-10" />}
      {cronogramas?.length === 0 && (
        <EmptyState mensagem="Nenhum cronograma disponível para você. Crie um cronograma para uma obra." />
      )}
      {obraSelecionada != null && (
        <PainelCronograma key={obraSelecionada} obraId={obraSelecionada} />
      )}

      <NovoCronogramaModal
        aberto={criando}
        obras={obrasSemCronograma}
        onFechar={() => setCriando(false)}
        onCriado={aoCriar}
      />
    </div>
  );
}
