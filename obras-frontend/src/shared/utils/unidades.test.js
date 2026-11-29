import { describe, expect, it } from 'vitest';
import { opcoesUnidade, UNIDADES_MEDIDA } from './unidades.js';

describe('opcoesUnidade', () => {
  it('dado um registro novo, então começa por "Selecione" e lista as unidades', () => {
    const opcoes = opcoesUnidade();
    expect(Object.keys(opcoes)[0]).toBe('');
    expect(opcoes['m³']).toBe(UNIDADES_MEDIDA['m³']);
  });

  it('dado um registro com unidade fora da lista, então mantém essa unidade como opção', () => {
    expect(opcoesUnidade('m3')).toHaveProperty('m3', 'm3');
  });

  it('dado um registro com unidade da lista, então não duplica a opção', () => {
    expect(Object.keys(opcoesUnidade('kg'))).toHaveLength(Object.keys(UNIDADES_MEDIDA).length + 1);
  });
});
