import {
  formatarDataIso,
  formatarMoeda,
  formatarPercentual,
} from '../../../shared/utils/formatadores.js';

// Rótulos e tons de exibição. As regras de alerta são do backend (RF-11).
export const NIVEIS_ALERTA = {
  CRITICO: { rotulo: 'Crítico', tom: 'vermelho' },
  ATENCAO: { rotulo: 'Atenção', tom: 'amarelo' },
};

export const SITUACOES_OBRA = {
  NORMAL: { rotulo: 'Normal', tom: 'verde' },
  ATENCAO: { rotulo: 'Atenção', tom: 'amarelo' },
  CRITICA: { rotulo: 'Crítica', tom: 'vermelho' },
};

export const STATUS_OBRA = {
  PLANEJADA: 'Planejada',
  EM_ANDAMENTO: 'Em andamento',
  PARALISADA: 'Paralisada',
  CONCLUIDA: 'Concluída',
  CANCELADA: 'Cancelada',
};

const DESCONHECIDO = { rotulo: '—', tom: 'cinza' };

// Aba da obra onde o problema de cada alerta é tratado.
const ABA_DO_ALERTA = {
  ORCAMENTO_ESTOURADO: 'orcamento',
  ORCAMENTO_EM_ATENCAO: 'orcamento',
  PRAZO_EM_ATRASO: 'cronograma',
  FASES_ATRASADAS: 'cronograma',
  MATERIAL_ESGOTADO: 'estoque',
  MATERIAL_ABAIXO_MINIMO: 'estoque',
  DEVOLUCAO_ATRASADA: 'equipamentos',
  OBRA_PARALISADA: 'resumo',
};

const ORDEM_SITUACAO = { CRITICA: 0, ATENCAO: 1, NORMAL: 2 };

const quantidade = new Intl.NumberFormat('pt-BR', { maximumFractionDigits: 3 });

export const nivelAlerta = (codigo) => NIVEIS_ALERTA[codigo] ?? DESCONHECIDO;

export const situacaoObra = (codigo) => SITUACOES_OBRA[codigo] ?? DESCONHECIDO;

export const rotuloStatusObra = (codigo) => STATUS_OBRA[codigo] ?? codigo ?? '—';

/** Página inicial da obra no painel (aba Resumo). */
export const rotaDaObra = (obraId) => `/obras/${obraId}/resumo`;

export const rotaDoAlerta = ({ obraId, tipo }) =>
  `/obras/${obraId}/${ABA_DO_ALERTA[tipo] ?? 'resumo'}`;

/** Obras críticas primeiro; dentro do mesmo nível, a ordem do backend. */
export const ordenarPorSituacao = (obras) =>
  [...obras].sort((a, b) => (ORDEM_SITUACAO[a.situacao] ?? 3) - (ORDEM_SITUACAO[b.situacao] ?? 3));

/** Quantidade com o substantivo concordando: 1 obra, 2 obras. */
export const contar = (quantidade, singular, plural) =>
  `${quantidade} ${quantidade === 1 ? singular : plural}`;

/** Desvio de prazo estimado no término da obra. */
export function textoDesvioPrazo(dias) {
  if (dias == null) return '—';
  if (dias === 0) return 'No prazo';
  const total = Math.abs(dias);
  const unidade = total === 1 ? 'dia' : 'dias';
  return dias > 0 ? `+${total} ${unidade}` : `${total} ${unidade} adiantado`;
}

/** Formata um valor do detalhe do alerta conforme o tipo enviado pelo backend. */
export function formatarValor({ tipo, valor, unidade }) {
  if (valor == null) return '—';
  switch (tipo) {
    case 'MOEDA':
      return formatarMoeda(Number(valor));
    case 'PERCENTUAL':
      return formatarPercentual(Number(valor));
    case 'QUANTIDADE':
      return `${quantidade.format(Number(valor))}${unidade ? ` ${unidade}` : ''}`;
    case 'DATA':
      return formatarDataIso(valor);
    case 'DIAS':
      return textoDesvioPrazo(Number(valor));
    default:
      return String(valor);
  }
}
