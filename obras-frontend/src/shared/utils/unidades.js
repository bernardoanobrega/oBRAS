// Unidades usuais em obra (planilha orçamentária e medições). O valor gravado é a sigla.
export const UNIDADES_MEDIDA = {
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

/** Opções do campo Unidade; mantém a unidade atual do registro mesmo que não esteja na lista. */
export const opcoesUnidade = (unidadeAtual = '') => {
  const opcoes = { '': 'Selecione', ...UNIDADES_MEDIDA };
  if (unidadeAtual && !(unidadeAtual in opcoes)) opcoes[unidadeAtual] = unidadeAtual;
  return opcoes;
};
