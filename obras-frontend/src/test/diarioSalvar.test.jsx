// @vitest-environment jsdom
import { cleanup, renderHook } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

vi.mock('../features/obras/api/diarioApi.js', () => ({
  criarDiario: vi.fn(async () => ({ id: 99 })),
  editarDiario: vi.fn(async () => ({ id: 3 })),
  criarOcorrencia: vi.fn(),
  criarOcorrenciaRapida: vi.fn(),
  editarOcorrencia: vi.fn(),
  excluirDiario: vi.fn(),
  excluirOcorrencia: vi.fn(),
}));
vi.mock('../features/obras/api/useDiario.js', () => ({ useDiario: vi.fn() }));

import { criarDiario, editarDiario } from '../features/obras/api/diarioApi.js';
import { useDiario } from '../features/obras/api/useDiario.js';
import { useDiarioF3 } from '../features/obras/hooks/useDiarioF3.js';

const FORM = { data: '2026-11-20', clima: 'NUBLADO', descricao: 'Concretagem', equipePresenteIds: [] };

beforeEach(() => {
  vi.clearAllMocks();
  // há um diário SELECIONADO na lista (id 3): é a situação em que o bug aparecia
  useDiario.mockReturnValue({
    resumos: [{ id: 3, data: '2026-11-18' }, { id: 5, data: '2026-11-19' }],
    diario: { id: 3, obraId: 1, data: '2026-11-18', clima: 'ENSOLARADO', ocorrencias: [] },
    selecionadoId: 3,
    carregando: false,
    erro: null,
    recarregar: vi.fn(),
    selecionarDiario: vi.fn(),
  });
});

afterEach(cleanup);

describe('useDiarioF3.salvarDiario', () => {
  it('novoDiarioCriaMesmoComOutroSelecionado', async () => {
    const { result } = renderHook(() => useDiarioF3('1'));
    await result.current.salvarDiario(FORM, null);
    expect(criarDiario).toHaveBeenCalledWith('1', expect.objectContaining({ data: '2026-11-20', clima: 'NUBLADO' }));
    expect(editarDiario).not.toHaveBeenCalled();
  });

  it('editarUsaODiarioDoModalENaoOSelecionado', async () => {
    const { result } = renderHook(() => useDiarioF3('1'));
    // o card clicado é o diário 5, mas o selecionado na lista é o 3
    await result.current.salvarDiario(FORM, { id: 5 });
    expect(editarDiario).toHaveBeenCalledWith('1', 5, expect.objectContaining({ clima: 'NUBLADO' }));
    expect(criarDiario).not.toHaveBeenCalled();
  });
});
