import { http } from "../../../shared/api/http.js";

const EQUIPAMENTOS = "/api/equipamentos";
const daObra = (obraId) => `/api/obras/${obraId}`;

const semVazios = (params) =>
  Object.fromEntries(
    Object.entries(params).filter(
      ([, v]) => v !== "" && v !== null && v !== undefined,
    ),
  );

// ---------- cadastro global (permissão global em MAQUINAS_EQUIPAMENTOS) ----------

/** Página do Spring: { content, totalElements, totalPages, number, size }. */
export const listarEquipamentos = (
  { status, tipo, busca, page = 0, size } = {},
  signal,
) =>
  http
    .get(EQUIPAMENTOS, {
      params: semVazios({ status, tipo, busca, page, size }),
      signal,
    })
    .then((r) => r.data);

export const buscarEquipamento = (id) =>
  http.get(`${EQUIPAMENTOS}/${id}`).then((r) => r.data);
export const cadastrarEquipamento = (dto) =>
  http.post(EQUIPAMENTOS, dto).then((r) => r.data);
export const editarEquipamento = (id, dto) =>
  http.put(`${EQUIPAMENTOS}/${id}`, dto).then((r) => r.data);
export const desativarEquipamento = (id) =>
  http.patch(`${EQUIPAMENTOS}/${id}/desativar`).then((r) => r.data);
export const reativarEquipamento = (id) =>
  http.patch(`${EQUIPAMENTOS}/${id}/reativar`).then((r) => r.data);

export const listarHistorico = (equipamentoId, signal) =>
  http
    .get(`${EQUIPAMENTOS}/${equipamentoId}/alocacoes`, { signal })
    .then((r) => r.data);

// ---------- por obra (permissão na obra) ----------

export const listarAlocacoesDaObra = (obraId, signal) =>
  http.get(`${daObra(obraId)}/equipamentos`, { signal }).then((r) => r.data);

/** Equipamentos disponíveis para alocar. Acessível a quem tem permissão na obra. */
export const listarDisponiveisDaObra = (
  obraId,
  { busca, page = 0, size } = {},
  signal,
) =>
  http
    .get(`${daObra(obraId)}/equipamentos/disponiveis`, {
      params: semVazios({ busca, page, size }),
      signal,
    })
    .then((r) => r.data);

export const alocarEquipamento = (obraId, equipamentoId, dto) =>
  http
    .post(`${daObra(obraId)}/equipamentos/${equipamentoId}/alocacoes`, dto)
    .then((r) => r.data);

export const devolverEquipamento = (obraId, equipamentoId, dto) =>
  http
    .patch(`${daObra(obraId)}/equipamentos/${equipamentoId}/devolver`, dto)
    .then((r) => r.data);

/** Exige EDITAR na obra de origem (rota) e CRIAR na obra de destino (corpo). */
export const transferirEquipamento = (obraId, equipamentoId, dto) =>
  http
    .patch(`${daObra(obraId)}/equipamentos/${equipamentoId}/transferir`, dto)
    .then((r) => r.data);

export const prorrogarAlocacao = (obraId, alocacaoId, dto) =>
  http
    .patch(`${daObra(obraId)}/alocacoes/${alocacaoId}/prorrogar`, dto)
    .then((r) => r.data);

// ---------- apoio (cópia mínima: uma feature não importa de outra) ----------

export const listarObrasVisiveis = (signal) =>
  http.get("/api/obras", { signal }).then((r) => r.data);

export const listarEquipeDaObra = (obraId, signal) =>
  http.get(`${daObra(obraId)}/equipe`, { signal }).then((r) => r.data);
