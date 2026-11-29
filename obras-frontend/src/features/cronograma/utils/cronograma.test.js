import { describe, expect, it } from 'vitest';
import {
  derivarMarcos,
  diasDeDesvio,
  filtrarFases,
  formatarDataCurta,
  formatarPercentualInteiro,
  janelaDoPeriodo,
  limitesDaLinhaDoTempo,
  paraDecimal,
  podeConcluir,
  posicaoNaLinhaDoTempo,
  proximaOrdem,
  resumirMarcos,
  rotuloObra,
  severidadeAtrasos,
  situacao,
} from './cronograma.js';

const fase = (extra) => ({
  id: 1,
  codigo: 'F-01',
  nome: 'Terraplenagem',
  ordem: 1,
  status: 'EM_ANDAMENTO',
  situacao: 'EM_DIA',
  percentualConcluido: 50,
  desvioDias: 0,
  inicioPrevisto: '2026-01-01',
  fimPrevisto: '2026-01-10',
  inicioReal: null,
  fimReal: null,
  ...extra,
});

describe('situacao', () => {
  it('devolve rótulo e tom da situação de prazo', () => {
    expect(situacao('ATRASADA')).toEqual({ rotulo: 'Atrasada', tom: 'vermelho' });
  });

  it('usa traço para código desconhecido', () => {
    expect(situacao('XYZ').rotulo).toBe('—');
  });
});

describe('formatação', () => {
  it('abrevia o ano da data ISO', () => {
    expect(formatarDataCurta('2026-08-15')).toBe('15/08/26');
    expect(formatarDataCurta(null)).toBe('—');
  });

  it('arredonda e limita o percentual', () => {
    expect(formatarPercentualInteiro(67.6)).toBe('68%');
    expect(formatarPercentualInteiro(130)).toBe('100%');
    expect(formatarPercentualInteiro(undefined)).toBe('0%');
  });

  it('paraDecimal aceita vírgula e converte vazio em null', () => {
    expect(paraDecimal('12,5')).toBe('12.5');
    expect(paraDecimal(' ')).toBeNull();
  });

  it('rotuloObra usa o nome ou o número', () => {
    expect(rotuloObra(2, [{ id: 2, nome: 'Residencial' }])).toBe('Residencial');
    expect(rotuloObra(7, [])).toBe('Obra #7');
  });
});

describe('janelaDoPeriodo', () => {
  it('mês corrente inclui o último dia do mês', () => {
    expect(janelaDoPeriodo('MES', '2026-02-10')).toEqual({ inicio: '2026-02-01', fim: '2026-02-28' });
  });

  it('próximos e últimos 30 dias partem de hoje', () => {
    expect(janelaDoPeriodo('PROXIMOS_30', '2026-01-15')).toEqual({ inicio: '2026-01-15', fim: '2026-02-14' });
    expect(janelaDoPeriodo('ULTIMOS_30', '2026-01-15')).toEqual({ inicio: '2025-12-16', fim: '2026-01-15' });
  });

  it('todo o período não restringe', () => {
    expect(janelaDoPeriodo('TODO', '2026-01-15')).toBeNull();
  });
});

describe('filtrarFases', () => {
  const fases = [
    fase({ id: 1 }),
    fase({ id: 2, codigo: 'F-02', nome: 'Fundações', inicioPrevisto: '2026-03-01', fimPrevisto: '2026-03-31' }),
  ];

  it('busca por código ou nome ignorando acento e caixa', () => {
    expect(filtrarFases(fases, { busca: 'fundacoes' }, '2026-01-01').map((f) => f.id)).toEqual([2]);
    expect(filtrarFases(fases, { busca: 'f-01' }, '2026-01-01').map((f) => f.id)).toEqual([1]);
  });

  it('período mantém só as fases que cruzam a janela', () => {
    const resultado = filtrarFases(fases, { periodo: 'MES' }, '2026-03-10');
    expect(resultado.map((f) => f.id)).toEqual([2]);
  });

  it('fase específica filtra por id', () => {
    expect(filtrarFases(fases, { faseId: '1' }, '2026-01-01')).toHaveLength(1);
    expect(filtrarFases(fases, { faseId: '' }, '2026-01-01')).toHaveLength(2);
  });
});

describe('linha do tempo', () => {
  const fases = [
    fase({ inicioPrevisto: '2026-01-01', fimPrevisto: '2026-01-10' }),
    fase({ id: 2, inicioPrevisto: '2026-01-11', fimPrevisto: '2026-01-20' }),
  ];
  const limites = limitesDaLinhaDoTempo(fases);

  it('a primeira fase começa em 0% e ocupa metade', () => {
    expect(posicaoNaLinhaDoTempo(fases[0], limites)).toEqual({ esquerda: 0, largura: 50 });
  });

  it('a segunda fase começa em 50%', () => {
    expect(posicaoNaLinhaDoTempo(fases[1], limites)).toEqual({ esquerda: 50, largura: 50 });
  });

  it('sem fases não há limites', () => {
    expect(limitesDaLinhaDoTempo([])).toBeNull();
  });
});

describe('regras de exibição', () => {
  it('só conclui fase em andamento com 100%', () => {
    expect(podeConcluir(fase({ percentualConcluido: 100 }))).toBe(true);
    expect(podeConcluir(fase({ percentualConcluido: 99 }))).toBe(false);
    expect(podeConcluir(fase({ status: 'NAO_INICIADA', percentualConcluido: 100 }))).toBe(false);
  });

  it('proximaOrdem soma 1 à maior ordem', () => {
    expect(proximaOrdem([])).toBe(1);
    expect(proximaOrdem([fase({ ordem: 3 }), fase({ ordem: 1 })])).toBe(4);
  });

  it('dias de desvio só para atrasada ou concluída com atraso', () => {
    expect(diasDeDesvio(fase({ situacao: 'ATRASADA', desvioDias: 9 }))).toBe(9);
    expect(diasDeDesvio(fase({ situacao: 'CONCLUIDA', desvioDias: -2 }))).toBeNull();
    expect(diasDeDesvio(fase({ situacao: 'EM_DIA' }))).toBeNull();
  });

  it('severidade dos atrasos', () => {
    expect(severidadeAtrasos(0).rotulo).toBe('Em dia');
    expect(severidadeAtrasos(2).rotulo).toBe('Atenção');
    expect(severidadeAtrasos(4).rotulo).toBe('Crítico');
  });
});

describe('derivarMarcos', () => {
  const fases = [
    fase({ id: 1, nome: 'Terraplenagem', status: 'CONCLUIDA', situacao: 'CONCLUIDA', inicioReal: '2026-01-02', fimReal: '2026-01-09' }),
    fase({ id: 2, nome: 'Fundações', situacao: 'ATRASADA', inicioPrevisto: '2026-01-11', fimPrevisto: '2026-02-01' }),
    fase({ id: 3, nome: 'Cobertura', status: 'CANCELADA', situacao: 'CANCELADA' }),
  ];
  const marcos = derivarMarcos(fases, '2026-03-01');

  it('gera início + conclusão de cada fase não cancelada, em ordem de data', () => {
    expect(marcos.map((m) => m.rotulo)).toEqual([
      'Obra iniciada',
      'Terraplenagem concluída',
      'Fundações concluída',
    ]);
  });

  it('classifica o estado de cada marco', () => {
    expect(marcos.map((m) => m.estado)).toEqual(['CONCLUIDO', 'CONCLUIDO', 'ATRASADO']);
    expect(resumirMarcos(marcos)).toEqual({ total: 3, concluidos: 2 });
  });

  it('sem fases ativas não há marcos', () => {
    expect(derivarMarcos([], '2026-03-01')).toEqual([]);
  });
});
