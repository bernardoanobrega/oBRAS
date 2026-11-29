import { http } from '../../../shared/api/http.js';

const urlCronograma = (obraId) => `/api/obras/${obraId}/cronograma`;
const urlFase = (obraId, faseId) => `${urlCronograma(obraId)}/fases/${faseId}`;

export const listarObras = (signal) => http.get('/api/obras', { signal }).then((r) => r.data);

export const listarCronogramas = (signal) =>
  http.get('/api/cronogramas', { signal }).then((r) => r.data);

export const buscarCronograma = (obraId, signal) =>
  http.get(urlCronograma(obraId), { signal }).then((r) => r.data);

export const criarCronograma = (obraId) =>
  http.post(urlCronograma(obraId)).then((r) => r.data);

export const cancelarCronograma = (obraId) =>
  http.patch(`${urlCronograma(obraId)}/cancelar`).then((r) => r.data);

export const adicionarFase = (obraId, dto) =>
  http.post(`${urlCronograma(obraId)}/fases`, dto).then((r) => r.data);

export const removerFase = (obraId, faseId) => http.delete(urlFase(obraId, faseId));

export const cancelarFase = (obraId, faseId) =>
  http.patch(`${urlFase(obraId, faseId)}/cancelar`).then((r) => r.data);

export const concluirFase = (obraId, faseId, dto) =>
  http.patch(`${urlFase(obraId, faseId)}/concluir`, dto).then((r) => r.data);

export const listarAvancos = (obraId, faseId, signal) =>
  http.get(`${urlFase(obraId, faseId)}/avancos`, { signal }).then((r) => r.data);

export const registrarAvanco = (obraId, faseId, dto) =>
  http.post(`${urlFase(obraId, faseId)}/avancos`, dto).then((r) => r.data);

export const listarFasesAtrasadas = (obraId, dataReferencia, signal) =>
  http
    .get(`${urlCronograma(obraId)}/fases/atrasadas`, { params: { dataReferencia }, signal })
    .then((r) => r.data);

// Medições (UC08 e UC09): aferição pelo Mestre de Obras e validação pelo Gestor da Obra.
export const listarMedicoes = (obraId, signal) =>
  http.get(`${urlCronograma(obraId)}/medicoes`, { signal }).then((r) => r.data);

export const aferirMedicao = (obraId, faseId, dto) =>
  http.post(`${urlFase(obraId, faseId)}/medicoes`, dto).then((r) => r.data);

export const aprovarMedicao = (obraId, medicaoId) =>
  http.patch(`${urlCronograma(obraId)}/medicoes/${medicaoId}/aprovar`).then((r) => r.data);

export const rejeitarMedicao = (obraId, medicaoId, dto) =>
  http.patch(`${urlCronograma(obraId)}/medicoes/${medicaoId}/rejeitar`, dto).then((r) => r.data);
