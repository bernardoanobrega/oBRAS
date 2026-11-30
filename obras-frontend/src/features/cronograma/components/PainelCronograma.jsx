import { useCallback, useEffect, useMemo, useState } from 'react';
import Badge from '../../../shared/components/ui/Badge.jsx';
import Button from '../../../shared/components/ui/Button.jsx';
import Spinner from '../../../shared/components/ui/Spinner.jsx';
import EmptyState from '../../../shared/components/feedback/EmptyState.jsx';
import ErrorState from '../../../shared/components/feedback/ErrorState.jsx';
import { useConfirmar } from '../../../shared/components/feedback/Confirmacao.jsx';
import { mensagemErro, requisicaoCancelada } from '../../../shared/api/http.js';
import { usePermissao } from '../../../shared/auth/usePermissao.js';
import {
  buscarCronograma,
  cancelarCronograma,
  cancelarFase,
  removerFase,
} from '../api/cronogramaApi.js';
import {
  cronogramaEditavel,
  derivarMarcos,
  faseEncerrada,
  filtrarFases,
  hojeIso,
  limitesDaLinhaDoTempo,
  podeAferirMedicao,
  podeConcluir,
  podeRegistrarAvanco,
  podeRemover,
  proximaOrdem,
  statusCronograma,
} from '../utils/cronograma.js';
import FiltrosCronograma from './FiltrosCronograma.jsx';
import IndicadoresCronograma from './IndicadoresCronograma.jsx';
import LinhaDoTempo from './LinhaDoTempo.jsx';
import MarcosCronograma from './MarcosCronograma.jsx';
import NovoCronogramaModal from './NovoCronogramaModal.jsx';
import FaseFormModal from './FaseFormModal.jsx';
import AvancosFaseModal from './AvancosFaseModal.jsx';
import ConcluirFaseModal from './ConcluirFaseModal.jsx';
import MedicaoFormModal from './MedicaoFormModal.jsx';
import MedicoesCronograma from './MedicoesCronograma.jsx';

const HTTP_NAO_ENCONTRADO = 404;
const MODULO = 'CRONOGRAMA';
const SEM_MODAL = { tipo: null, faseId: null };

/**
 * Painel de cronograma de uma obra. Indicadores, linha do tempo e marcos 
 */
export default function PainelCronograma({ obraId }) {
  const { pode: podeNoSistema, carregando: carregandoPermissoes } = usePermissao(obraId);
  const [cronograma, setCronograma] = useState(null);
  const [semCronograma, setSemCronograma] = useState(false);
  const [erro, setErro] = useState(null);
  const [modal, setModal] = useState(SEM_MODAL);
  const [busca, setBusca] = useState('');
  const [periodo, setPeriodo] = useState('TODO');
  const [faseSelecionada, setFaseSelecionada] = useState('');
  const [mostrarTodas, setMostrarTodas] = useState(false);
  const [versaoMedicoes, setVersaoMedicoes] = useState(0);
  const confirmar = useConfirmar();

  const hoje = useMemo(() => hojeIso(), []);
  const pode = useCallback((acao) => podeNoSistema(MODULO, acao), [podeNoSistema]);

  const carregar = useCallback(
    async (signal) => {
      setErro(null);
      try {
        setCronograma(await buscarCronograma(obraId, signal));
        setSemCronograma(false);
      } catch (e) {
        if (requisicaoCancelada(e)) return;
        if (e.response?.status === HTTP_NAO_ENCONTRADO) {
          setCronograma(null);
          setSemCronograma(true);
        } else {
          setErro(mensagemErro(e));
        }
      }
    },
    [obraId],
  );

  useEffect(() => {
    const controle = new AbortController();
    carregar(controle.signal);
    return () => controle.abort();
  }, [carregar]);

  const fases = useMemo(() => cronograma?.fases ?? [], [cronograma]);
  const limites = useMemo(() => limitesDaLinhaDoTempo(fases), [fases]);
  const marcos = useMemo(() => derivarMarcos(fases, hoje), [fases, hoje]);
  const faseIdEfetivo = fases.some((fase) => String(fase.id) === faseSelecionada)
    ? faseSelecionada
    : '';
  const filtradas = useMemo(
    () => filtrarFases(fases, { busca, periodo, faseId: faseIdEfetivo }, hoje),
    [fases, busca, periodo, faseIdEfetivo, hoje],
  );

  const fecharModal = useCallback(() => setModal(SEM_MODAL), []);
  const aposSalvar = () => {
    fecharModal();
    carregar();
  };

  async function executar(acao) {
    try {
      await acao();
      carregar();
    } catch (e) {
      setErro(mensagemErro(e));
    }
  }

  async function cancelarDoCronograma() {
    const ok = await confirmar({
      titulo: 'Cancelar cronograma?',
      mensagem: 'As fases não concluídas serão canceladas e o cronograma não poderá mais ser alterado.',
      textoConfirmar: 'Cancelar cronograma',
      perigo: true,
    });
    if (ok) executar(() => cancelarCronograma(obraId));
  }

  if (erro) return <ErrorState mensagem={erro} onTentarNovamente={() => carregar()} />;
  if (carregandoPermissoes || (!cronograma && !semCronograma)) return <Spinner className="mt-10" />;

  if (semCronograma) {
    return (
      <div className="space-y-3">
        <EmptyState mensagem="Esta obra ainda não possui cronograma." />
        {pode('CRIAR') && (
          <div className="flex justify-center">
            <Button onClick={() => setModal({ tipo: 'novo', faseId: null })}>Criar cronograma</Button>
          </div>
        )}
        <NovoCronogramaModal
          aberto={modal.tipo === 'novo'}
          obraIdFixo={obraId}
          onFechar={fecharModal}
          onCriado={aposSalvar}
        />
      </div>
    );
  }

  const editavel = cronogramaEditavel(cronograma);
  const status = statusCronograma(cronograma.status);
  const faseDoModal = fases.find((fase) => fase.id === modal.faseId) ?? null;

  function acoesDaFase(fase) {
    const registra = editavel && pode('EDITAR') && podeRegistrarAvanco(fase);
    const acoes = [
      {
        rotulo: registra ? 'Registrar avanço' : 'Histórico de avanços',
        aoClicar: () => setModal({ tipo: 'avancos', faseId: fase.id }),
      },
    ];
    if (pode('CRIAR') && podeAferirMedicao(fase)) {
      acoes.push({
        rotulo: 'Registrar medição',
        aoClicar: () => setModal({ tipo: 'medicao', faseId: fase.id }),
      });
    }
    if (editavel && pode('EDITAR')) {
      acoes.push({
        rotulo: 'Concluir fase',
        aoClicar: () => setModal({ tipo: 'concluir', faseId: fase.id }),
        desabilitada: !podeConcluir(fase),
        dica: podeConcluir(fase)
          ? undefined
          : 'Só é possível concluir uma fase em andamento com 100% de avanço',
      });
    }
    if (editavel && pode('EXCLUIR')) {
      acoes.push({
        rotulo: 'Cancelar fase',
        aoClicar: async () => {
          const ok = await confirmar({
            titulo: 'Cancelar fase?',
            mensagem: `A fase ${fase.codigo} - ${fase.nome} será cancelada.`,
            textoConfirmar: 'Cancelar fase',
            perigo: true,
          });
          if (ok) executar(() => cancelarFase(obraId, fase.id));
        },
        desabilitada: faseEncerrada(fase),
        dica: faseEncerrada(fase) ? 'Fase concluída ou já cancelada' : undefined,
      });
      acoes.push({
        rotulo: 'Remover fase',
        aoClicar: async () => {
          const ok = await confirmar({
            titulo: 'Remover fase?',
            mensagem: `A fase ${fase.codigo} - ${fase.nome} será removida do cronograma.`,
            textoConfirmar: 'Remover fase',
            perigo: true,
          });
          if (ok) executar(() => removerFase(obraId, fase.id));
        },
        desabilitada: !podeRemover(fase),
        dica: podeRemover(fase) ? undefined : 'Só fases não iniciadas podem ser removidas',
      });
    }
    return acoes;
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center gap-3">
        <FiltrosCronograma
          fases={fases}
          periodo={periodo}
          onPeriodo={setPeriodo}
          faseId={faseIdEfetivo}
          onFase={setFaseSelecionada}
        />
        <div className="ml-auto flex flex-wrap items-center gap-2">
          {!editavel && <Badge tom={status.tom}>{status.rotulo}</Badge>}
          {editavel && pode('EXCLUIR') && (
            <Button variante="secundario" onClick={cancelarDoCronograma}>
              Cancelar cronograma
            </Button>
          )}
          {editavel && pode('CRIAR') && (
            <Button onClick={() => setModal({ tipo: 'novaFase', faseId: null })}>Nova fase</Button>
          )}
        </div>
      </div>

      <IndicadoresCronograma indicadores={cronograma.indicadores} />

      <div className="grid gap-6 lg:grid-cols-3">
        <LinhaDoTempo
          fases={fases}
          filtradas={filtradas}
          limites={limites}
          busca={busca}
          onBusca={setBusca}
          mostrarTodas={mostrarTodas}
          onAlternarMostrarTodas={() => setMostrarTodas((atual) => !atual)}
          acoesDaFase={acoesDaFase}
        />
        <MarcosCronograma marcos={marcos} />
      </div>

      <MedicoesCronograma
        obraId={obraId}
        versao={versaoMedicoes}
        podeRegistrar={pode('CRIAR') && fases.some(podeAferirMedicao)}
        podeAvaliar={pode('APROVAR')}
        onRegistrar={(faseId) => setModal({ tipo: 'medicao', faseId })}
      />

      <FaseFormModal
        aberto={modal.tipo === 'novaFase'}
        obraId={obraId}
        ordemSugerida={proximaOrdem(fases)}
        onFechar={fecharModal}
        onSalvo={aposSalvar}
      />
      <AvancosFaseModal
        aberto={modal.tipo === 'avancos'}
        obraId={obraId}
        fase={faseDoModal}
        podeRegistrar={
          faseDoModal != null && editavel && pode('EDITAR') && podeRegistrarAvanco(faseDoModal)
        }
        onFechar={fecharModal}
        onAlterado={() => carregar()}
      />
      <MedicaoFormModal
        aberto={modal.tipo === 'medicao'}
        obraId={obraId}
        fases={fases}
        faseInicialId={modal.faseId}
        onFechar={fecharModal}
        onSalvo={() => {
          fecharModal();
          setVersaoMedicoes((versao) => versao + 1);
        }}
      />
      <ConcluirFaseModal
        aberto={modal.tipo === 'concluir'}
        obraId={obraId}
        fase={faseDoModal}
        onFechar={fecharModal}
        onConcluida={aposSalvar}
      />
    </div>
  );
}
