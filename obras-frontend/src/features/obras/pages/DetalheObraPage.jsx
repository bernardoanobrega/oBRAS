import { useState } from 'react';
import { ArrowRight } from 'lucide-react';
import { Link, useParams } from 'react-router-dom';
import { mensagemErro } from '../../../shared/api/http.js';
import Can from '../../../shared/auth/Can.jsx';
import ErrorState from '../../../shared/components/feedback/ErrorState.jsx';
import Spinner from '../../../shared/components/ui/Spinner.jsx';
import {
  adaptarClimaPainel,
  adaptarEquipePainel,
  adaptarFotosPainel,
  adaptarOcorrenciasPainel,
} from '../adapters/adaptarSecoesPainel.js';
import { paraHeader } from '../api/adaptadores.js';
import { criarOcorrenciaRapida } from '../api/diarioApi.js';
import OcorrenciaRapidaModal from '../components/diario/OcorrenciaRapidaModal.jsx';
import { usePainelObra } from '../hooks/usePainelObra.js';
import EditarParametrosModal from '../components/EditarParametrosModal.jsx';
import ObraAcoesMenu from '../components/ObraAcoesMenu.jsx';
import ClimaDiaCard from '../components/detalhe/ClimaDiaCard.jsx';
import EquipeResumo from '../components/detalhe/EquipeResumo.jsx';
import { KpiGrid } from '../components/detalhe/KpiCard.jsx';
import MuralFotos from '../components/MuralFotos.jsx';
import ObraHeader from '../components/detalhe/ObraHeader.jsx';
import OcorrenciasRecentes from '../components/detalhe/OcorrenciasRecentes.jsx';
import { BOTAO_VERDE } from '../components/detalhe/tokens.js';
import { hojeIso } from '../../../shared/utils/formatadores.js';

function mensagemFalha(erro) {
  if (erro?.mensagem) return erro.mensagem;
  const status = erro?.response?.status;
  if (status === 403) return 'Você não tem permissão para visualizar esta obra.';
  if (status === 404) return 'Obra não encontrada.';
  return mensagemErro(erro);
}

function LinkSeta({ to, children }) {
  return (
    <Link to={to} className="link-seta">
      {children}
      <span className="c">
        <ArrowRight size={13} aria-hidden="true" />
      </span>
    </Link>
  );
}

export default function DetalheObraPage() {
  const { obraId } = useParams();
  const { painel, carregando, erro, recarregar } = usePainelObra(obraId);
  const [editando, setEditando] = useState(false);
  const [novaOcorrencia, setNovaOcorrencia] = useState(false);

  const casca = 'space-y-6 rounded-2xl bg-fundo px-4 pb-4 pt-0 font-sans text-texto md:px-6 md:pb-6 md:pt-0';

  if (carregando) {
    return (
      <div className={casca}>
        <h2 className="sr-only">Detalhe de Obra</h2>
        <Spinner className="py-16" />
      </div>
    );
  }

  if (erro && !painel) {
    const status = erro?.response?.status;
    const podeRepetir = !erro?.mensagem && ![400, 403, 404].includes(status);
    return (
      <div className={casca}>
        <h2 className="sr-only">Detalhe de Obra</h2>
        <ErrorState mensagem={mensagemFalha(erro)} onTentarNovamente={podeRepetir ? recarregar : undefined} />
      </div>
    );
  }

  const obra = paraHeader(painel?.obra);
  const equipe = adaptarEquipePainel(painel?.equipe);
  const ocorrencias = adaptarOcorrenciasPainel(painel?.ocorrencias);
  const fotos = adaptarFotosPainel(painel);
  const clima = adaptarClimaPainel(painel?.clima);

  return (
    <div className={casca}>
      <h2 className="sr-only">Detalhe de Obra</h2>
      <section className="cartao" aria-labelledby="titulo-obra">
        <ObraHeader
          obra={obra}
          acoes={
            <ObraAcoesMenu
              obra={painel?.obra}
              obraId={obraId}
              onAcao={recarregar}
              onEditar={() => setEditando(true)}
              onNovaOcorrencia={() => setNovaOcorrencia(true)}
            />
          }
        />
        <ClimaDiaCard clima={clima} />
      </section>

      {erro && (
        <div role="alert" className="flex items-center justify-between gap-3 rounded-lg border border-perigo/40 bg-perigo-fundo p-3 text-xs text-perigo">
          <span>Não foi possível carregar o diário desta obra.</span>
          <button type="button" onClick={recarregar} className="min-h-[44px] px-2 font-semibold text-perigo">
            Tentar novamente
          </button>
        </div>
      )}

      {clima.semDiario && (
        <div role="status" className="rounded-lg border border-borda bg-superficie p-3 text-xs text-texto-fraco">
          Sem diário registrado para hoje. Equipe alocada continua disponível; presença e clima não foram medidos.
        </div>
      )}

      <h2 className="secao-titulo">Indicadores <b>da Obra</b></h2>
      <KpiGrid
        kpis={painel?.kpis ?? {}}
        maoDeObra={painel?.maoDeObra ?? null}
        acoes={{
          cronograma: (
            <Can modulo="CRONOGRAMA" acao="VISUALIZAR" obraId={obraId}>
              <LinkSeta to={`/obras/${obraId}/cronograma`}>Ver cronograma</LinkSeta>
            </Can>
          ),
          orcamento: (
            <Can modulo="ORCAMENTO" acao="VISUALIZAR" obraId={obraId}>
              <LinkSeta to={`/obras/${obraId}/orcamento`}>Ver orçamento</LinkSeta>
            </Can>
          ),
          equipe: (
            <Can modulo="DETALHES_OBRA" acao="VISUALIZAR" obraId={obraId}>
              <LinkSeta to={`/obras/${obraId}/equipe`}>Gerenciar equipe</LinkSeta>
            </Can>
          ),
        }}
      />

      <h2 className="secao-titulo">Equipe <b>e Evidências</b></h2>
      <div className="grid grid-cols-1 items-start gap-6 xl:grid-cols-[1fr_400px]">
        <div className="space-y-6">
          <EquipeResumo
            equipe={equipe}
            acao={
              <Can modulo="DETALHES_OBRA" acao="VISUALIZAR" obraId={obraId}>
                <Link to={`/obras/${obraId}/equipe`} className={BOTAO_VERDE}>
                  Gerenciar equipe <ArrowRight size={14} aria-hidden="true" />
                </Link>
              </Can>
            }
          />
          <OcorrenciasRecentes
            ocorrencias={ocorrencias}
            acao={
              <Can modulo="DETALHES_OBRA" acao="VISUALIZAR" obraId={obraId}>
                <Link to={`/obras/${obraId}/diario`} className={BOTAO_VERDE}>
                  Ver diário <ArrowRight size={14} aria-hidden="true" />
                </Link>
              </Can>
            }
          />
        </div>
        <MuralFotos obraId={obraId} fotos={fotos} destaque />
      </div>

      {/* O modal só pergunta o clima se não houver diário de hoje: o painel informa a data do diário que conhece. */}
      <OcorrenciaRapidaModal
        aberto={novaOcorrencia}
        data={hojeIso()}
        resumos={painel?.clima?.data ? [{ data: painel.clima.data }] : []}
        onFechar={() => setNovaOcorrencia(false)}
        onSalvar={(payload) => criarOcorrenciaRapida(obraId, payload)}
        onSalvo={() => {
          setNovaOcorrencia(false);
          recarregar();
        }}
      />

      <EditarParametrosModal
        aberto={editando}
        obra={painel?.obra}
        obraId={obraId}
        onFechar={() => setEditando(false)}
        onSalvo={() => {
          setEditando(false);
          recarregar();
        }}
      />
    </div>
  );
}
