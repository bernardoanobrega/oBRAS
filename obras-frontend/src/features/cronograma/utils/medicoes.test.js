import { describe, expect, it } from 'vitest';
import {
  contarPendentes,
  filtrarMedicoes,
  formatarQuantidade,
  podeAferirMedicao,
  statusMedicao,
} from './cronograma.js';

const MEDICOES = [
  { id: 1, status: 'AGUARDANDO_VALIDACAO' },
  { id: 2, status: 'APROVADA' },
  { id: 3, status: 'AGUARDANDO_VALIDACAO' },
  { id: 4, status: 'REJEITADA' },
];

describe('medições', () => {
  it('dado o filtro Todas, então devolve todas as medições', () => {
    expect(filtrarMedicoes(MEDICOES, 'TODAS')).toHaveLength(4);
  });

  it('dado um status, então devolve só as medições nele', () => {
    expect(filtrarMedicoes(MEDICOES, 'AGUARDANDO_VALIDACAO').map(({ id }) => id)).toEqual([1, 3]);
  });

  it('dado medições pendentes, então conta as que aguardam validação', () => {
    expect(contarPendentes(MEDICOES)).toBe(2);
  });

  it('dado uma fase cancelada, então não permite aferir medição', () => {
    expect(podeAferirMedicao({ status: 'CANCELADA' })).toBe(false);
    expect(podeAferirMedicao({ status: 'CONCLUIDA' })).toBe(true);
  });

  it('dado uma quantidade, então formata no padrão brasileiro com a unidade', () => {
    expect(formatarQuantidade('1250.5', 'm²')).toBe('1.250,5 m²');
  });

  it('dado um status conhecido, então devolve rótulo e tom', () => {
    expect(statusMedicao('REJEITADA')).toEqual({ rotulo: 'Rejeitada', tom: 'vermelho' });
  });
});
