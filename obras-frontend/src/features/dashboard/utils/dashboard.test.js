import { describe, expect, it } from 'vitest';
import {
  contar,
  formatarValor,
  nivelAlerta,
  ordenarPorSituacao,
  rotaDoAlerta,
  textoDesvioPrazo,
} from './dashboard.js';

describe('textoDesvioPrazo', () => {
  it('dado nenhum cronograma, então mostra traço', () => {
    expect(textoDesvioPrazo(null)).toBe('—');
  });

  it('dado desvio zero, então está no prazo', () => {
    expect(textoDesvioPrazo(0)).toBe('No prazo');
  });

  it('dado atraso, então mostra os dias com sinal', () => {
    expect(textoDesvioPrazo(14)).toBe('+14 dias');
    expect(textoDesvioPrazo(1)).toBe('+1 dia');
  });

  it('dado adiantamento, então informa os dias adiantados', () => {
    expect(textoDesvioPrazo(-3)).toBe('3 dias adiantado');
  });
});

describe('formatarValor', () => {
  it('dado uma quantidade, então formata no padrão brasileiro com a unidade', () => {
    expect(formatarValor({ tipo: 'QUANTIDADE', valor: '1250.5', unidade: 'kg' })).toBe(
      '1.250,5 kg',
    );
  });

  it('dado um percentual, então acrescenta o símbolo', () => {
    expect(formatarValor({ tipo: 'PERCENTUAL', valor: '120.00' })).toMatch(/120.*%/);
  });

  it('dado uma data ISO, então mostra dia, mês e ano', () => {
    expect(formatarValor({ tipo: 'DATA', valor: '2026-11-15' })).toBe('15/11/2026');
  });

  it('dado valor ausente, então mostra traço', () => {
    expect(formatarValor({ tipo: 'MOEDA', valor: null })).toBe('—');
  });
});

describe('rotaDoAlerta', () => {
  it('dado um alerta de estoque, então leva à aba de estoque da obra', () => {
    expect(rotaDoAlerta({ obraId: 3, tipo: 'MATERIAL_ESGOTADO' })).toBe('/obras/3/estoque');
  });

  it('dado um tipo desconhecido, então leva ao resumo da obra', () => {
    expect(rotaDoAlerta({ obraId: 3, tipo: 'NOVO' })).toBe('/obras/3/resumo');
  });
});

describe('ordenarPorSituacao', () => {
  it('dado obras de situações diferentes, então as críticas vêm primeiro', () => {
    const obras = [
      { obraId: 1, situacao: 'NORMAL' },
      { obraId: 2, situacao: 'CRITICA' },
      { obraId: 3, situacao: 'ATENCAO' },
    ];

    expect(ordenarPorSituacao(obras).map(({ obraId }) => obraId)).toEqual([2, 3, 1]);
  });
});

describe('contar', () => {
  it('dado uma unidade, então usa o singular', () => {
    expect(contar(1, 'obra', 'obras')).toBe('1 obra');
  });

  it('dado zero ou mais de uma, então usa o plural', () => {
    expect(contar(0, 'obra', 'obras')).toBe('0 obras');
    expect(contar(3, 'obra', 'obras')).toBe('3 obras');
  });
});

describe('nivelAlerta', () => {
  it('dado um nível conhecido, então devolve rótulo e tom', () => {
    expect(nivelAlerta('CRITICO')).toEqual({ rotulo: 'Crítico', tom: 'vermelho' });
  });
});
