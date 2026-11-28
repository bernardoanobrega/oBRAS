import { http } from '../../../shared/api/http.js';

/*
 * Equipe da obra (L25). Rotas implementadas pelo Thierry no L20–L22 (AlocacaoObraController e CargoController).
 */

/**
 * L22. GET /api/obras/{obraId}/alocacoes → 200, só alocações ativas da obra.
 * Formato esperado: [{ id, usuarioId, nome, cargos: [{ id, nome }], dataInicio: 'AAAA-MM-DD' }]
 */
export const listarAlocacoes = (obraId) => http.get(`/api/obras/${obraId}/alocacoes`).then((r) => r.data);

/** L22. POST /api/obras/{obraId}/alocacoes { usuarioId, cargoIds } → 201. Duplicado → 409/422. */
export const alocar = (obraId, dto) => http.post(`/api/obras/${obraId}/alocacoes`, dto).then((r) => r.data);

/** L22. PUT /api/obras/{obraId}/alocacoes/{id}/cargos { cargoIds } → 200. */
export const alterarCargos = (obraId, alocacaoId, dto) =>
  http.put(`/api/obras/${obraId}/alocacoes/${alocacaoId}/cargos`, dto).then((r) => r.data);

/**
 * PATCH /api/obras/{obraId}/alocacoes/{id}/encerrar → 204. Encerra (data fim), não apaga.
 * O contrato do L22 dizia DELETE; o backend implementou PATCH .../encerrar.
 */
export const encerrarAlocacao = (obraId, alocacaoId) =>
  http.patch(`/api/obras/${obraId}/alocacoes/${alocacaoId}/encerrar`).then((r) => r.data);

/**
 * Fora do contrato original do L22, implementado pelo Thierry. GET /api/cargos → [{ id, nome }].
 * Exige DETALHES_OBRA:CRIAR ou EDITAR (global ou em alguma obra): quem aloca precisa listar os cargos.
 */
export const listarCargos = () => http.get('/api/cargos').then((r) => r.data);

/**
 * Fora do contrato original do L22, implementado pelo Thierry. GET /api/obras/{obraId}/alocacoes/candidatos → [{ id, nome }].
 * Usuários ativos que ainda não estão alocados na obra. Exige só DETALHES_OBRA:CRIAR da obra,
 * e não USUARIOS:VISUALIZAR global (que é o que /api/usuarios exige).
 */
export const listarCandidatos = (obraId) =>
  http.get(`/api/obras/${obraId}/alocacoes/candidatos`).then((r) => r.data);
