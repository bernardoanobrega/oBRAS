// @vitest-environment jsdom
import { cleanup, renderHook } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

vi.mock('../features/obras/api/diarioApi.js', () => ({
  criarDiario: vi.fn(async () => ({ id: 99 })),
  editarDiario: vi.fn(async () => ({ id: 3 })),
  criarOcorrencia: vi.fn(),
  criarOcorrenciaRapida: vi.fn(),
  editarOcorrencia: vi.fn(),
  excluirDiario: vi.fn(async () => {}),
  excluirOcorrencia: vi.fn(),
  excluirFoto: vi.fn(async () => {}),
}));
vi.mock('../features/obras/api/useDiario.js', () => ({ useDiario: vi.fn() }));

import { criarDiario, editarDiario, excluirDiario, excluirFoto } from '../features/obras/api/diarioApi.js';
import { useDiario } from '../features/obras/api/useDiario.js';
import { useDiarioComAcoes } from '../features/obras/hooks/useDiarioComAcoes.js';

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

describe('useDiarioComAcoes.salvarDiario', () => {
  it('novoDiarioCriaMesmoComOutroSelecionado', async () => {
    const { result } = renderHook(() => useDiarioComAcoes('1'));
    await result.current.salvarDiario(FORM, null);
    expect(criarDiario).toHaveBeenCalledWith('1', expect.objectContaining({ data: '2026-11-20', clima: 'NUBLADO' }));
    expect(editarDiario).not.toHaveBeenCalled();
  });

  it('editarUsaODiarioDoModalENaoOSelecionado', async () => {
    const { result } = renderHook(() => useDiarioComAcoes('1'));
    // o card clicado é o diário 5, mas o selecionado na lista é o 3
    await result.current.salvarDiario(FORM, { id: 5 });
    expect(editarDiario).toHaveBeenCalledWith('1', 5, expect.objectContaining({ clima: 'NUBLADO' }));
    expect(criarDiario).not.toHaveBeenCalled();
  });
});

describe('useDiarioComAcoes.removerDiario', () => {
  it('excluiODiarioDoModalENaoOSelecionado', async () => {
    const { result } = renderHook(() => useDiarioComAcoes('1'));
    // o selecionado na lista é o 3, mas o modal aberto é o do diário 5
    await result.current.removerDiario({ id: 5 });
    expect(excluirDiario).toHaveBeenCalledWith('1', 5);
  });

  it('semDiarioNaoChamaApi', async () => {
    const { result } = renderHook(() => useDiarioComAcoes('1'));
    await result.current.removerDiario(null);
    expect(excluirDiario).not.toHaveBeenCalled();
  });
});

describe('useDiarioComAcoes.removerFoto', () => {
  it('excluiAFotoDaObraERecarrega', async () => {
    const { result } = renderHook(() => useDiarioComAcoes('1'));
    await result.current.removerFoto({ id: 42, legenda: 'Fachada' });
    expect(excluirFoto).toHaveBeenCalledWith('1', 42);
    expect(useDiario.mock.results[0].value.recarregar).toHaveBeenCalled();
  });

  it('fotoSemIdNaoChamaApi', async () => {
    const { result } = renderHook(() => useDiarioComAcoes('1'));
    await result.current.removerFoto({ legenda: 'sem id' });
    expect(excluirFoto).not.toHaveBeenCalled();
  });
});
