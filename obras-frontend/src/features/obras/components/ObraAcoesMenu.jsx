import { useState } from 'react';
import { Check, Pause, Play, SlidersHorizontal, TriangleAlert, X } from 'lucide-react';
import { mensagemErro } from '../../../shared/api/http.js';
import Can from '../../../shared/auth/Can.jsx';
import { ACOES_OBRA } from '../api/obrasApi.js';
import { BOTAO_PRIMARIO, BOTAO_SECUNDARIO } from './detalhe/tokens.js';

export const CONFIRMACOES = {
  concluir: 'Concluir obra? A equipe será encerrada ao concluir.',
  cancelar: 'Cancelar obra? A equipe será encerrada ao cancelar.',
};

export const ROTULOS_ACAO = {
  iniciar: 'Iniciar obra',
  paralisar: 'Paralisar obra',
  retomar: 'Retomar obra',
  concluir: 'Concluir obra',
  cancelar: 'Cancelar obra',
};

const ICONES_ACAO = {
  iniciar: Play,
  paralisar: Pause,
  retomar: Play,
  concluir: Check,
  cancelar: X,
};

const CLASSES_ACAO = {
  iniciar: 'btn-pill-solido',
  paralisar: 'btn-pill',
  retomar: 'btn-pill',
  concluir: 'btn-pill-solido',
  cancelar: 'btn-pill-perigo',
};

export function confirmarAcao(acao, confirmar) {
  const pergunta = CONFIRMACOES[acao];
  if (!pergunta) return true;
  const fn = typeof confirmar === 'function' ? confirmar : globalThis.confirm;
  return Boolean(fn?.(pergunta));
}

export function mensagemErroAcao(acao, erro) {
  const status = erro?.response?.status ?? erro?.status ?? null;
  const detalhe = erro?.response?.data?.mensagem
    ?? erro?.data?.mensagem
    ?? erro?.mensagem
    ?? mensagemErro(erro);
  if (status === 422) return detalhe;
  return `${ROTULOS_ACAO[acao] ?? 'Ação'} não pôde ser concluída. ${detalhe}`;
}

function temResponsavel(responsavelId, responsavel) {
  if (responsavel && typeof responsavel === 'object') {
    if ('definido' in responsavel) return Boolean(responsavel.definido);
    return Boolean(responsavel.id ?? responsavel.usuarioId ?? responsavel.nome);
  }
  return Boolean(responsavel ?? (responsavelId != null && responsavelId !== ''));
}

export function acoesDisponiveis(status, { responsavelId, responsavel } = {}) {
  const atual = String(status ?? '').toUpperCase();
  const comResponsavel = temResponsavel(responsavelId, responsavel);
  if (atual === 'PLANEJADA') return comResponsavel ? ['iniciar', 'cancelar'] : ['cancelar'];
  if (atual === 'EM_ANDAMENTO') return ['paralisar', 'concluir', 'cancelar'];
  if (atual === 'PARALISADA') return ['retomar', 'cancelar'];
  return [];
}

export default function ObraAcoesMenu({ obra, obraId, confirmar, executarAcao, onAcao, onEditar, onNovaOcorrencia }) {
  const [erro, setErro] = useState(null);
  const id = obra?.id ?? obraId;
  const acoes = acoesDisponiveis(obra?.status, {
    responsavelId: obra?.responsavelId,
    responsavel: obra?.responsavel,
  });
  const inicioBloqueado = String(obra?.status ?? '').toUpperCase() === 'PLANEJADA' && !acoes.includes('iniciar');

  async function agir(acao) {
    if (!confirmarAcao(acao, confirmar)) return;
    setErro(null);
    try {
      const executar = executarAcao ?? ACOES_OBRA[acao];
      await executar(id);
      await onAcao?.();
    } catch (falha) {
      setErro(mensagemErroAcao(acao, falha));
    }
  }

  return (
    <>
      <Can modulo="DETALHES_OBRA" acao="EDITAR" obraId={id}>
        <button type="button" onClick={onEditar} className={`${BOTAO_SECUNDARIO} min-h-[44px] md:min-h-[36px]`}>
          <SlidersHorizontal size={14} /> Editar Parâmetros
        </button>
        {acoes.map((acao) => {
          const Icone = ICONES_ACAO[acao];
          return (
            <button
              key={acao}
              type="button"
              onClick={() => agir(acao)}
              className={`${CLASSES_ACAO[acao]} inline-flex items-center gap-2 min-h-[44px] md:min-h-[36px]`}
            >
              <Icone size={14} /> {ROTULOS_ACAO[acao]}
            </button>
          );
        })}
        {inicioBloqueado && (
          <button
            type="button"
            disabled
            title="Defina o responsável técnico antes de iniciar a obra."
            className="btn-pill inline-flex items-center gap-2 min-h-[44px] md:min-h-[36px] opacity-60"
          >
            <Play size={14} /> Iniciar obra (responsável técnico obrigatório)
          </button>
        )}
      </Can>
      <Can modulo="DETALHES_OBRA" acao="CRIAR" obraId={id}>
        {/* abre a ocorrência rápida no próprio painel (cria o diário de hoje se faltar), sem ir para o Diário */}
        <button type="button" onClick={onNovaOcorrencia} className={`${BOTAO_PRIMARIO} min-h-[44px] md:min-h-[36px]`}>
          <TriangleAlert size={14} /> Nova Ocorrência
        </button>
      </Can>
      {erro && (
        <p role="alert" className="w-full text-xs text-perigo">
          {erro}
        </p>
      )}
    </>
  );
}
