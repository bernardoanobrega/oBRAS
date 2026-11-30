import { useState } from 'react';
import { useParams } from 'react-router-dom';
import { mensagemErro } from '../../../shared/api/http.js';
import Can from '../../../shared/auth/Can.jsx';
import { usePermissao } from '../../../shared/auth/usePermissao.js';
import { useConfirmar } from '../../../shared/components/feedback/Confirmacao.jsx';
import ErrorState from '../../../shared/components/feedback/ErrorState.jsx';
import Button from '../../../shared/components/ui/Button.jsx';
import Spinner from '../../../shared/components/ui/Spinner.jsx';
import { buscarDiario } from '../api/diarioApi.js';
import { formatarDataIso } from '../../../shared/utils/formatadores.js';
import DiarioDetalhe from '../components/diario/DiarioDetalhe.jsx';
import DiarioFormModal from '../components/diario/DiarioFormModal.jsx';
import DiarioLista from '../components/diario/DiarioLista.jsx';
import OcorrenciaFormModal from '../components/diario/OcorrenciaFormModal.jsx';
import OcorrenciaRapidaModal from '../components/diario/OcorrenciaRapidaModal.jsx';
import { useDiarioComAcoes } from '../hooks/useDiarioComAcoes.js';
import { Badge } from '../components/detalhe/primitivos.jsx';
import { hojeIso } from '../../../shared/utils/formatadores.js';

function resumoDescricao(texto, limite = 80) {
  const limpo = String(texto ?? '').trim();
  return limpo.length > limite ? `${limpo.slice(0, limite - 1)}…` : limpo;
}

/**
 * Pergunta antes de excluir; só chama a API se a pessoa confirmar.
 * confirmar (o do useConfirmar) e excluir são parâmetros para poder testar sem navegador.
 * Devolve true se excluiu, false se a pessoa voltou.
 */
export async function excluirComConfirmacao(ocorrencia, { confirmar, excluir }) {
  const descricao = resumoDescricao(ocorrencia?.descricao);
  const ok = await confirmar({
    titulo: 'Excluir ocorrência?',
    mensagem: `${descricao ? `"${descricao}" ` : 'A ocorrência '}e as fotos dela deixam de aparecer no diário e no painel. O registro continua na auditoria.`,
    textoConfirmar: 'Excluir ocorrência',
    perigo: true,
  });
  if (!ok) return false;
  await excluir(ocorrencia);
  return true;
}

/**
 * Excluir o diário leva junto as ocorrências e as fotos do dia (cascata lógica, L36).
 * Caso típico: diário criado com a data errada, já que a data não se edita.
 */
export async function excluirDiarioComConfirmacao(diario, { confirmar, excluir }) {
  const data = formatarDataIso(diario?.data);
  const total = Array.isArray(diario?.ocorrencias) ? diario.ocorrencias.length : 0;
  const levaJunto = total === 0
    ? 'O diário não tem ocorrências.'
    : `${total === 1 ? 'A ocorrência' : `As ${total} ocorrências`} e as fotos deste dia também deixam de aparecer.`;
  const ok = await confirmar({
    titulo: `Excluir diário de ${data}?`,
    mensagem: `${levaJunto} O registro continua na auditoria, e a data fica livre para um novo diário.`,
    textoConfirmar: 'Excluir diário',
    perigo: true,
  });
  if (!ok) return false;
  await excluir(diario);
  return true;
}

/** Mesmo padrão da ocorrência: só chama a API se a pessoa confirmar. */
export async function excluirFotoComConfirmacao(foto, { confirmar, excluir }) {
  const legenda = resumoDescricao(foto?.legenda);
  const ok = await confirmar({
    titulo: 'Excluir foto?',
    mensagem: `${legenda ? `A foto "${legenda}"` : 'A foto'} deixa de aparecer no diário e no painel. O registro continua na auditoria.`,
    textoConfirmar: 'Excluir foto',
    perigo: true,
  });
  if (!ok) return false;
  await excluir(foto);
  return true;
}

function mensagemFalha(erro) {
  if (erro?.mensagem) return erro.mensagem;
  const status = erro?.response?.status;
  if (status === 403) return 'Você não tem permissão para visualizar o diário desta obra.';
  if (status === 404) return 'Obra não encontrada.';
  return mensagemErro(erro);
}

export default function DiarioPage() {
  const { obraId } = useParams();
  const { pode, carregando: carregandoPermissao } = usePermissao(obraId);
  const {
    resumos,
    diario,
    selecionadoId,
    carregando,
    erro,
    recarregar,
    selecionarDiario,
    salvarDiario,
    removerDiario,
    salvarOcorrencia,
    removerOcorrencia,
    removerFoto,
    salvarOcorrenciaRapida,
  } = useDiarioComAcoes(obraId);
  const dataDiarioIso = String(diario?.data ?? '').slice(0, 10) || hojeIso();
  const [modal, setModal] = useState({ tipo: null, alvo: null });
  const [erroAcao, setErroAcao] = useState(null);
  const confirmar = useConfirmar();
  const podeCriar = !carregandoPermissao && pode('DETALHES_OBRA', 'CRIAR');
  const podeEditar = !carregandoPermissao && pode('DETALHES_OBRA', 'EDITAR');

  const casca = 'space-y-6 rounded-2xl bg-fundo p-4 font-sans text-texto md:p-6';
  const fechar = () => setModal({ tipo: null, alvo: null });

  async function abrirEdicaoDiario(resumo) {
    setErroAcao(null);
    try {
      const completo = await buscarDiario(obraId, resumo.id);
      setModal({ tipo: 'diario', alvo: completo });
    } catch (err) {
      setErroAcao(mensagemErro(err));
    }
  }

  async function excluirOcorrencia(ocorrencia) {
    setErroAcao(null);
    try {
      await excluirComConfirmacao(ocorrencia, { confirmar, excluir: removerOcorrencia });
    } catch (err) {
      setErroAcao(mensagemErro(err));
    }
  }

  // erro aqui sobe para o modal, que fica aberto e mostra a mensagem (ex.: 403)
  async function excluirDiarioDoModal(alvo) {
    const excluiu = await excluirDiarioComConfirmacao(alvo, { confirmar, excluir: removerDiario });
    if (excluiu) fechar();
  }

  async function excluirFotoDoMural(foto) {
    setErroAcao(null);
    try {
      await excluirFotoComConfirmacao(foto, { confirmar, excluir: removerFoto });
    } catch (err) {
      setErroAcao(mensagemErro(err));
    }
  }

  if (carregando) {
    return (
      <div className={casca}>
        <Spinner className="py-16" />
      </div>
    );
  }

  if (erro) {
    const status = erro?.response?.status;
    const podeRepetir = !erro?.mensagem && ![400, 403, 404].includes(status);
    return (
      <div className={casca}>
        <ErrorState mensagem={mensagemFalha(erro)} onTentarNovamente={podeRepetir ? recarregar : undefined} />
      </div>
    );
  }

  return (
    <div className={casca}>
      <header className="flex flex-col gap-3 md:flex-row md:items-start md:justify-between">
        <div>
          <p className="text-xs text-texto-fraco">UC21 · RF-25, RF-26</p>
        </div>
        <div className="flex flex-wrap items-center gap-2">
          <Badge tom={podeCriar ? 'green' : 'neutral'}>{podeCriar ? 'Permissão de edição' : 'Somente leitura'}</Badge>
          {podeCriar && (
            <Can modulo="DETALHES_OBRA" acao="CRIAR" obraId={obraId}>
              <Button type="button" onClick={() => setModal({ tipo: 'diario', alvo: null })}>Novo diário</Button>
            </Can>
          )}
        </div>
      </header>

      <DiarioLista
        obraId={obraId}
        resumos={resumos}
        selecionadoId={selecionadoId}
        onSelecionar={selecionarDiario}
        onEditar={podeEditar ? abrirEdicaoDiario : undefined}
      />
      <DiarioDetalhe
        obraId={obraId}
        diario={diario}
        erroAcao={erroAcao}
        onEditar={(alvo) => setModal({ tipo: 'diario', alvo })}
        onNovaOcorrencia={() => setModal({ tipo: 'ocorrencia', alvo: null })}
        onOcorrenciaRapida={() => setModal({ tipo: 'rapida', alvo: null })}
        onEditarOcorrencia={(alvo) => setModal({ tipo: 'ocorrencia', alvo })}
        onExcluirOcorrencia={excluirOcorrencia}
        onExcluirFoto={excluirFotoDoMural}
        onRecarregar={recarregar}
      />

      <DiarioFormModal
        aberto={modal.tipo === 'diario'}
        obraId={obraId}
        diario={modal.tipo === 'diario' ? modal.alvo : null}
        onFechar={fechar}
        onSalvar={(formulario) => salvarDiario(formulario, modal.tipo === 'diario' ? modal.alvo : null)}
        onSalvo={fechar}
        onExcluir={excluirDiarioDoModal}
      />
      <OcorrenciaFormModal
        aberto={modal.tipo === 'ocorrencia'}
        ocorrencia={modal.tipo === 'ocorrencia' ? modal.alvo : null}
        dataDiario={dataDiarioIso}
        onFechar={fechar}
        onSalvar={(payload) => salvarOcorrencia(payload, modal.alvo)}
        onSalvo={fechar}
      />
      <OcorrenciaRapidaModal
        aberto={modal.tipo === 'rapida'}
        data={dataDiarioIso}
        resumos={resumos}
        onFechar={fechar}
        onSalvar={salvarOcorrenciaRapida}
        onSalvo={fechar}
      />
    </div>
  );
}
