// Rótulos e tons de exibição. A classificação em si é calculada pelo backend (RF-34).
export const SITUACOES = {
  ELABORACAO: { rotulo: 'Em elaboração', tom: 'azul' },
  SAUDAVEL: { rotulo: 'Saudável', tom: 'verde' },
  ATENCAO: { rotulo: 'Atenção', tom: 'amarelo' },
  CRITICA: { rotulo: 'Crítica', tom: 'vermelho' },
  CANCELADO: { rotulo: 'Cancelado', tom: 'cinza' },
};

const SITUACAO_DESCONHECIDA = { rotulo: '—', tom: 'cinza' };

export const ORIGENS_CUSTO = {
  MATERIAL: 'Material',
  MAO_DE_OBRA: 'Mão de obra',
  EQUIPAMENTO: 'Equipamento',
  SERVICO_TERCEIRIZADO: 'Serviço terceirizado',
  OUTRO: 'Outro',
};

// Unidades usuais de planilhas orçamentárias de obra (o valor gravado é a sigla).
export const UNIDADES_ITEM = {
  un: 'un — unidade',
  m: 'm — metro',
  'm²': 'm² — metro quadrado',
  'm³': 'm³ — metro cúbico',
  kg: 'kg — quilograma',
  t: 't — tonelada',
  L: 'L — litro',
  h: 'h — hora',
  dia: 'dia',
  mês: 'mês',
  pç: 'pç — peça',
  cj: 'cj — conjunto',
  sc: 'sc — saco',
  vb: 'vb — verba',
};

/** Opções do campo Unidade; mantém a unidade atual do item mesmo que não esteja na lista. */
export const opcoesUnidade = (unidadeAtual = '') => {
  const opcoes = { '': 'Selecione', ...UNIDADES_ITEM };
  if (unidadeAtual && !(unidadeAtual in opcoes)) opcoes[unidadeAtual] = unidadeAtual;
  return opcoes;
};

export const LIMITE_ALERTA_PADRAO = '90';

export const situacao = (codigo) => SITUACOES[codigo] ?? SITUACAO_DESCONHECIDA;

/** Nome da obra; usa o número se a obra não estiver na lista do usuário. */
export const rotuloObra = (obraId, obras = []) =>
  obras.find((obra) => obra.id === obraId)?.nome ?? `Obra #${obraId}`;

/** Campo numérico vazio vira null para o backend responder "Informe ..." em vez de erro de formato. */
export const paraDecimal = (texto) => {
  const valor = String(texto ?? '')
    .trim()
    .replace(',', '.');
  return valor === '' ? null : valor;
};
