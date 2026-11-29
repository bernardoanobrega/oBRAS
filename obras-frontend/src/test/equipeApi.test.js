import { beforeEach, describe, expect, it, vi } from 'vitest';

vi.mock('../shared/api/http.js', () => ({
  http: { get: vi.fn(), post: vi.fn(), put: vi.fn(), patch: vi.fn(), delete: vi.fn() },
}));

import { http } from '../shared/api/http.js';
import { alocar, alterarCargos, encerrarAlocacao, listarCandidatos, listarCargos } from '../features/obras/api/equipeApi.js';

const resposta = { data: { ok: true } };

beforeEach(() => {
  vi.clearAllMocks();
  for (const m of ['get', 'post', 'put', 'patch', 'delete']) http[m].mockResolvedValue(resposta);
});

describe('equipeApi (rotas reais do backend)', () => {
  it('encerrarUsaPatchEncerrarENaoDelete', async () => {
    await encerrarAlocacao(1, 10);
    expect(http.patch).toHaveBeenCalledWith('/api/obras/1/alocacoes/10/encerrar');
    expect(http.delete).not.toHaveBeenCalled();
  });

  it('alocarEnviaUsuarioECargos', async () => {
    await alocar(1, { usuarioId: 7, cargoIds: [1, 4] });
    expect(http.post).toHaveBeenCalledWith('/api/obras/1/alocacoes', { usuarioId: 7, cargoIds: [1, 4] });
  });

  it('alterarCargosUsaPut', async () => {
    await alterarCargos(1, 10, { cargoIds: [4] });
    expect(http.put).toHaveBeenCalledWith('/api/obras/1/alocacoes/10/cargos', { cargoIds: [4] });
  });

  it('cargosECandidatos', async () => {
    await listarCargos();
    await listarCandidatos(1);
    expect(http.get).toHaveBeenCalledWith('/api/cargos');
    expect(http.get).toHaveBeenCalledWith('/api/obras/1/alocacoes/candidatos');
  });
});
