import { beforeEach, describe, expect, it, vi } from "vitest";

vi.mock("../shared/api/http.js", () => ({
  http: { get: vi.fn(), post: vi.fn(), put: vi.fn(), patch: vi.fn() },
}));

import { http } from "../shared/api/http.js";
import {
  alocarEquipamento,
  cadastrarEquipamento,
  desativarEquipamento,
  devolverEquipamento,
  editarEquipamento,
  listarAlocacoesDaObra,
  listarDisponiveisDaObra,
  listarEquipamentos,
  listarHistorico,
  prorrogarAlocacao,
  reativarEquipamento,
  transferirEquipamento,
} from "../features/equipamentos/api/equipamentosApi.js";
import { PAGINA_EQUIPAMENTOS } from "../features/equipamentos/mocks/equipamentosMock.js";

beforeEach(() => {
  vi.resetAllMocks();
  http.get.mockResolvedValue({ data: "resposta" });
  http.post.mockResolvedValue({ data: "resposta" });
  http.put.mockResolvedValue({ data: "resposta" });
  http.patch.mockResolvedValue({ data: "resposta" });
});

describe("cadastro global", () => {
  it("listaOmitindoFiltrosVazios", async () => {
    const signal = new AbortController().signal;
    http.get.mockResolvedValue({ data: PAGINA_EQUIPAMENTOS });

    const pagina = await listarEquipamentos(
      { status: "", tipo: "MAQUINA", busca: "", page: 2, size: 20 },
      signal,
    );

    expect(http.get).toHaveBeenCalledWith("/api/equipamentos", {
      params: { tipo: "MAQUINA", page: 2, size: 20 },
      signal,
    });
    expect(pagina.totalElements).toBe(3);
  });

  it("cadastraEditaDesativaEReativa", async () => {
    await cadastrarEquipamento({ codigoPatrimonio: "PAT-1" });
    await editarEquipamento(12, { descricao: "Nova" });
    await desativarEquipamento(12);
    await reativarEquipamento(12);

    expect(http.post).toHaveBeenCalledWith("/api/equipamentos", {
      codigoPatrimonio: "PAT-1",
    });
    expect(http.put).toHaveBeenCalledWith("/api/equipamentos/12", {
      descricao: "Nova",
    });
    expect(http.patch).toHaveBeenCalledWith("/api/equipamentos/12/desativar");
    expect(http.patch).toHaveBeenCalledWith("/api/equipamentos/12/reativar");
  });

  it("buscaOHistoricoDoEquipamento", async () => {
    const signal = new AbortController().signal;
    await listarHistorico(12, signal);
    expect(http.get).toHaveBeenCalledWith("/api/equipamentos/12/alocacoes", {
      signal,
    });
  });
});

describe("por obra", () => {
  it("listaAsAlocacoesAtivasDaObra", async () => {
    const signal = new AbortController().signal;
    await listarAlocacoesDaObra(4, signal);
    expect(http.get).toHaveBeenCalledWith("/api/obras/4/equipamentos", {
      signal,
    });
  });

  it("listaDisponiveisDaObraComBusca", async () => {
    const signal = new AbortController().signal;
    await listarDisponiveisDaObra(4, { busca: "betoneira", size: 20 }, signal);
    expect(http.get).toHaveBeenCalledWith(
      "/api/obras/4/equipamentos/disponiveis",
      {
        params: { busca: "betoneira", page: 0, size: 20 },
        signal,
      },
    );
  });

  it("alocaDevolveETransfereNasRotasDaObra", async () => {
    await alocarEquipamento(4, 12, { responsavelId: 2 });
    await devolverEquipamento(4, 12, { observacao: null });
    await transferirEquipamento(4, 12, { obraDestinoId: 5 });

    expect(http.post).toHaveBeenCalledWith(
      "/api/obras/4/equipamentos/12/alocacoes",
      { responsavelId: 2 },
    );
    expect(http.patch).toHaveBeenCalledWith(
      "/api/obras/4/equipamentos/12/devolver",
      { observacao: null },
    );
    expect(http.patch).toHaveBeenCalledWith(
      "/api/obras/4/equipamentos/12/transferir",
      { obraDestinoId: 5 },
    );
  });

  it("prorrogaPelaAlocacao", async () => {
    await prorrogarAlocacao(4, 31, { novaDataPrevista: "2026-12-20" });
    expect(http.patch).toHaveBeenCalledWith(
      "/api/obras/4/alocacoes/31/prorrogar",
      {
        novaDataPrevista: "2026-12-20",
      },
    );
  });
});
