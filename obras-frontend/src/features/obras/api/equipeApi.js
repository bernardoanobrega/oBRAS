import { http } from '../../../shared/api/http.js';

export const listarAlocacoes = (obraId) => http.get(`/api/obras/${obraId}/alocacoes`).then((r) => r.data);

export const alocar = (obraId, dto) => http.post(`/api/obras/${obraId}/alocacoes`, dto).then((r) => r.data);

export const alterarCargos = (obraId, alocacaoId, dto) =>
  http.put(`/api/obras/${obraId}/alocacoes/${alocacaoId}/cargos`, dto).then((r) => r.data);

export const encerrarAlocacao = (obraId, alocacaoId) =>
  http.delete(`/api/obras/${obraId}/alocacoes/${alocacaoId}`).then((r) => r.data);

export const listarCargos = () => http.get('/api/cargos').then((r) => r.data);

export const listarCandidatos = (obraId) =>
  http.get(`/api/obras/${obraId}/alocacoes/candidatos`).then((r) => r.data);
