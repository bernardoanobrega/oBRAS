// @vitest-environment jsdom
import { cleanup, renderHook, waitFor } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

vi.mock('../features/obras/api/painelApi.js', () => ({ buscarPainelObra: vi.fn() }));
vi.mock('../features/obras/adapters/adaptarPainel.js', () => ({ adaptarPainel: (dto) => ({ nome: dto.nome }) }));

import { buscarPainelObra } from '../features/obras/api/painelApi.js';
import { usePainelObra } from '../features/obras/hooks/usePainelObra.js';

/** Promessa que o teste resolve quando quiser: simula uma resposta lenta da API. */
function adiada() {
  let resolver;
  const promessa = new Promise((r) => {
    resolver = r;
  });
  return { promessa, resolver };
}

beforeEach(() => vi.clearAllMocks());
afterEach(cleanup);

describe('usePainelObra', () => {
  it('carrega o painel da obra', async () => {
    buscarPainelObra.mockResolvedValue({ nome: 'Obra 1' });

    const { result } = renderHook(() => usePainelObra('1'));

    await waitFor(() => expect(result.current.carregando).toBe(false));
    expect(result.current.painel).toEqual({ nome: 'Obra 1' });
    expect(result.current.erro).toBeNull();
  });

  it('respostaAtrasadaDeOutraObraNaoSobrescreveATela', async () => {
    const obra1 = adiada();
    const obra2 = adiada();
    buscarPainelObra.mockImplementation((id) => (id === 1 ? obra1.promessa : obra2.promessa));

    const { result, rerender } = renderHook(({ id }) => usePainelObra(id), { initialProps: { id: '1' } });
    rerender({ id: '2' }); // a pessoa trocou de obra antes da obra 1 responder

    obra2.resolver({ nome: 'Obra 2' });
    await waitFor(() => expect(result.current.painel).toEqual({ nome: 'Obra 2' }));

    obra1.resolver({ nome: 'Obra 1' }); // chega atrasada: a guarda `vivo` descarta
    await Promise.resolve();
    expect(result.current.painel).toEqual({ nome: 'Obra 2' });
  });

  it('obraInvalidaNaoChamaApi', async () => {
    const { result } = renderHook(() => usePainelObra('abc'));

    await waitFor(() => expect(result.current.carregando).toBe(false));
    expect(result.current.erro).toEqual({ mensagem: 'Obra inválida.' });
    expect(buscarPainelObra).not.toHaveBeenCalled();
  });

  it('recarregarBuscaDeNovo', async () => {
    buscarPainelObra.mockResolvedValue({ nome: 'Obra 1' });
    const { result } = renderHook(() => usePainelObra('1'));
    await waitFor(() => expect(result.current.carregando).toBe(false));

    result.current.recarregar();

    await waitFor(() => expect(buscarPainelObra).toHaveBeenCalledTimes(2));
  });
});
