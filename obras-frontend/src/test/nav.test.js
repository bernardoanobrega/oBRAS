import { describe, expect, it } from 'vitest';
import { ITENS_MENU, tituloDaRota } from '../app/nav.js';

describe('tituloDaRota', () => {
  it('dado a rota de um item do menu, então retorna o rótulo do item', () => {
    expect(tituloDaRota('/orcamento')).toBe('Orçamento');
  });

  it('dado uma página dentro de uma obra, então retorna Detalhe de Obra', () => {
    expect(tituloDaRota('/obras/1/cronograma')).toBe('Detalhe de Obra');
  });

  it('dado uma rota que só começa igual a um item, então não confunde os itens', () => {
    expect(tituloDaRota('/obrasx')).toBe('Sistema de Gestão de Obras');
  });
});

describe('ITENS_MENU', () => {
  it('dado os casos de uso do sistema, então o menu não tem Configurações (sem UC/RF)', () => {
    expect(ITENS_MENU.map(({ to }) => to)).not.toContain('/configuracoes');
  });
});
