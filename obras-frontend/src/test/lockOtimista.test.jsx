// @vitest-environment jsdom
import { cleanup, renderHook } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

vi.mock('../features/obras/api/diarioApi.js', () => ({
  criarDiario: vi.fn(async () => ({ id: 99 })),
  editarDiario: vi.fn(async () => ({ id: 3, versao: 5 })),
  criarOcorrencia: vi.fn(async () => ({ id: 70 })),
  criarOcorrenciaRapida: vi.fn(),
  editarOcorrencia: vi.fn(async () => ({ id: 7, versao: 2 })),
  excluirDiario: vi.fn(),
  excluirOcorrencia: vi.fn(),
}));
vi.mock('../features/obras/api/useDiario.js', () => ({ useDiario: vi.fn() }));

import { criarDiario, criarOcorrencia, editarDiario, editarOcorrencia } from '../features/obras/api/diarioApi.js';
import { useDiario } from '../features/obras/api/useDiario.js';
import { MENSAGEM_CONFLITO, useDiarioComAcoes } from '../features/obras/hooks/useDiarioComAcoes.js';
import { mensagemErro } from '../shared/api/http.js';

const FORM = { data: '2026-11-18', clima: 'NUBLADO', descricao: 'Concretagem', equipePresenteIds: [] };
const OCORRENCIA = { categoria: 'OUTRO', descricao: 'Fachada', dataHora: '2026-11-18T10:00:00', paralisacao: null };
const conflito = () => Object.assign(new Error('409'), {
  response: { status: 409, data: { status: 409, mensagem: 'O registro foi alterado por outra operação. Tente novamente.' } },
});

let recarregar;

beforeEach(() => {
  vi.clearAllMocks();
  recarregar = vi.fn();
  useDiario.mockReturnValue({
    resumos: [{ id: 3, data: '2026-11-18' }],
    diario: { id: 3, obraId: 1, data: '2026-11-18', clima: 'ENSOLARADO', versao: 4, ocorrencias: [] },
    selecionadoId: 3,
    carregando: false,
    erro: null,
    recarregar,
    selecionarDiario: vi.fn(),
  });
});

afterEach(cleanup);

describe('lock otimista no diário (ADR-23)', () => {
  it('editarDiarioEnviaAVersaoLida', async () => {
    const { result } = renderHook(() => useDiarioComAcoes('1'));
    await result.current.salvarDiario(FORM, { id: 3, versao: 4 });
    expect(editarDiario).toHaveBeenCalledWith('1', 3, expect.objectContaining({ clima: 'NUBLADO', versao: 4 }));
  });

  it('criarDiarioNaoEnviaVersao', async () => {
    const { result } = renderHook(() => useDiarioComAcoes('1'));
    await result.current.salvarDiario(FORM, null);
    expect(criarDiario.mock.calls[0][1]).not.toHaveProperty('versao');
  });

  it('editarOcorrenciaEnviaAVersaoLida', async () => {
    const { result } = renderHook(() => useDiarioComAcoes('1'));
    await result.current.salvarOcorrencia(OCORRENCIA, { id: 7, versao: 1 });
    expect(editarOcorrencia).toHaveBeenCalledWith('1', 7, expect.objectContaining({ descricao: 'Fachada', versao: 1 }));
  });

  it('criarOcorrenciaNaoEnviaVersao', async () => {
    const { result } = renderHook(() => useDiarioComAcoes('1'));
    await result.current.salvarOcorrencia(OCORRENCIA, null);
    expect(criarOcorrencia.mock.calls[0][2]).not.toHaveProperty('versao');
  });

  it('conflito409RecarregaEAvisaOQueFazer', async () => {
    editarDiario.mockRejectedValueOnce(conflito());
    editarOcorrencia.mockRejectedValueOnce(conflito());
    const { result } = renderHook(() => useDiarioComAcoes('1'));

    const erroDiario = await result.current.salvarDiario(FORM, { id: 3, versao: 4 }).catch((e) => e);
    const erroOcorrencia = await result.current.salvarOcorrencia(OCORRENCIA, { id: 7, versao: 1 }).catch((e) => e);

    expect(mensagemErro(erroDiario)).toBe(MENSAGEM_CONFLITO);
    expect(mensagemErro(erroOcorrencia)).toBe(MENSAGEM_CONFLITO);
    expect(recarregar).toHaveBeenCalledTimes(2);
  });

  it('outroErroNaoRecarregaNemTrocaMensagem', async () => {
    const erro422 = Object.assign(new Error('422'), { response: { status: 422, data: { mensagem: 'Clima obrigatório' } } });
    editarDiario.mockRejectedValueOnce(erro422);
    const { result } = renderHook(() => useDiarioComAcoes('1'));

    const erro = await result.current.salvarDiario(FORM, { id: 3, versao: 4 }).catch((e) => e);

    expect(mensagemErro(erro)).toBe('Clima obrigatório');
    expect(recarregar).not.toHaveBeenCalled();
  });

  it('normalizarMantemAVersaoDoDiarioEDasOcorrencias', async () => {
    const { normalizarDiarioDto } = await import('../features/obras/adapters/diarioFormulario.js');
    const d = normalizarDiarioDto({ id: 3, versao: 4, equipePresente: [], ocorrencias: [{ id: 7, versao: 1 }] });
    expect(d.versao).toBe(4);
    expect(d.ocorrencias[0].versao).toBe(1);
  });
});
