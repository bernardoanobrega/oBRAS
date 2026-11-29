import { useCallback, useEffect, useState } from 'react';
import Spinner from '../../../shared/components/ui/Spinner.jsx';
import EmptyState from '../../../shared/components/feedback/EmptyState.jsx';
import ErrorState from '../../../shared/components/feedback/ErrorState.jsx';
import { mensagemErro, requisicaoCancelada } from '../../../shared/api/http.js';
import { buscarDashboard } from '../api/dashboardApi.js';
import AlertaDetalheModal from '../components/AlertaDetalheModal.jsx';
import IndicadoresDashboard from '../components/IndicadoresDashboard.jsx';
import ListaAlertas from '../components/ListaAlertas.jsx';
import TabelaObras from '../components/TabelaObras.jsx';

/** UC03: dashboard multi-obras com saúde financeira, prazos e alertas (RF-09 a RF-13). */
export default function DashboardPage() {
  const [dashboard, setDashboard] = useState(null);
  const [erro, setErro] = useState(null);
  const [alertaSelecionado, setAlertaSelecionado] = useState(null);

  const carregar = useCallback(async (signal) => {
    setErro(null);
    try {
      setDashboard(await buscarDashboard(signal));
    } catch (e) {
      if (!requisicaoCancelada(e)) setErro(mensagemErro(e));
    }
  }, []);

  useEffect(() => {
    const controle = new AbortController();
    carregar(controle.signal);
    return () => controle.abort();
  }, [carregar]);

  if (erro) return <ErrorState mensagem={erro} onTentarNovamente={() => carregar()} />;
  if (!dashboard) return <Spinner className="mt-10" />;
  if (dashboard.obras.length === 0) {
    return (
      <EmptyState mensagem="Nenhuma obra cadastrada ainda. Cadastre uma obra em Detalhe de Obra." />
    );
  }

  return (
    <div className="space-y-4">
      <IndicadoresDashboard resumo={dashboard.resumo} />
      <div className="grid gap-4 xl:grid-cols-3">
        <div className="min-w-0 xl:col-span-2">
          <TabelaObras obras={dashboard.obras} />
        </div>
        <ListaAlertas alertas={dashboard.alertas} onSelecionar={setAlertaSelecionado} />
      </div>
      <AlertaDetalheModal alerta={alertaSelecionado} onFechar={() => setAlertaSelecionado(null)} />
    </div>
  );
}
