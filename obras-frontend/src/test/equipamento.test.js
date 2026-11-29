import { describe, expect, it } from "vitest";
import {
  ALOCACOES,
  EQUIPE,
  EQUIPAMENTOS,
  OBRAS,
} from "../features/equipamentos/mocks/equipamentosMock.js";
import {
  SEM_SELECAO,
  contarAtrasadas,
  diaSeguinteIso,
  formularioAlocacaoInicial,
  formularioEquipamentoInicial,
  hojeIso,
  indexarPor,
  opcoesDeEquipamentos,
  opcoesDeMembros,
  opcoesDeObras,
  paraCorpoAlocacao,
  paraCorpoDevolucao,
  paraCorpoEdicaoEquipamento,
  paraCorpoEquipamento,
  paraCorpoProrrogacao,
  paraCorpoTransferencia,
  rotuloObra,
  rotuloResponsavel,
  rotuloStatus,
  rotuloTipo,
  situacaoDaAlocacao,
  tomDoStatus,
  validarAlocacao,
  validarEquipamento,
  validarProrrogacao,
  validarTransferencia,
} from "../features/equipamentos/utils/equipamentos.js";

const HOJE = "2026-11-28";
const EQUIPAMENTO_VALIDO = {
  codigoPatrimonio: "PAT-001",
  descricao: "Betoneira 400L",
  tipo: "MAQUINA",
};
const ALOCACAO_VALIDA = {
  ...formularioAlocacaoInicial(),
  equipamentoId: "12",
  obraDestinoId: "5",
  responsavelId: "2",
  dataPrevistaDevolucao: "2026-12-10",
  observacao: "",
};

describe("rótulos e tons", () => {
  it("rotulosConhecidosEFallback", () => {
    expect(rotuloTipo("FERRAMENTA")).toBe("Ferramenta");
    expect(rotuloStatus("ALOCADO")).toBe("Alocado");
    expect(rotuloStatus("NOVO")).toBe("NOVO");
    expect(rotuloStatus(null)).toBe("—");
  });

  it("cadaStatusTemUmTomDoTema", () => {
    expect(tomDoStatus("DISPONIVEL")).toBe("verde");
    expect(tomDoStatus("ALOCADO")).toBe("azul");
    expect(tomDoStatus("INATIVO")).toBe("cinza");
  });
});

describe("datas", () => {
  it("hojeIsoUsaZerosAEsquerda", () => {
    expect(hojeIso(new Date(2026, 0, 5))).toBe("2026-01-05");
  });

  it("diaSeguinteViraMesEAno", () => {
    expect(diaSeguinteIso("2026-02-28")).toBe("2026-03-01");
    expect(diaSeguinteIso("2026-12-31")).toBe("2027-01-01");
  });
});

describe("validarEquipamento", () => {
  it("formularioValidoNaoTemErros", () => {
    expect(validarEquipamento(EQUIPAMENTO_VALIDO)).toEqual({});
  });

  it("exigeCodigoDescricaoETipo", () => {
    const erros = validarEquipamento({
      codigoPatrimonio: " ",
      descricao: "",
      tipo: "",
    });
    expect(Object.keys(erros).sort()).toEqual([
      "codigoPatrimonio",
      "descricao",
      "tipo",
    ]);
  });

  it("rejeitaTextosAcimaDoLimiteDoBanco", () => {
    const erros = validarEquipamento({
      ...EQUIPAMENTO_VALIDO,
      codigoPatrimonio: "x".repeat(51),
      descricao: "x".repeat(301),
    });
    expect(erros.codigoPatrimonio).toBe("Máximo de 50 caracteres.");
    expect(erros.descricao).toBe("Máximo de 300 caracteres.");
  });

  it("edicaoNaoValidaOCodigoQueNaoMuda", () => {
    const erros = validarEquipamento(
      { ...EQUIPAMENTO_VALIDO, codigoPatrimonio: "" },
      { edicao: true },
    );
    expect(erros).toEqual({});
  });
});

describe("corpos das requisições", () => {
  it("cadastroAparaEspacos", () => {
    const form = {
      codigoPatrimonio: " PAT-9 ",
      descricao: "  Serra  ",
      tipo: "FERRAMENTA",
    };
    expect(paraCorpoEquipamento(form)).toEqual({
      codigoPatrimonio: "PAT-9",
      descricao: "Serra",
      tipo: "FERRAMENTA",
    });
  });

  it("edicaoNaoEnviaOCodigo", () => {
    expect(paraCorpoEdicaoEquipamento(EQUIPAMENTO_VALIDO)).toEqual({
      descricao: "Betoneira 400L",
      tipo: "MAQUINA",
    });
  });

  it("formularioDeEdicaoAbrePreenchidoComODto", () => {
    expect(formularioEquipamentoInicial(EQUIPAMENTOS[1])).toEqual({
      codigoPatrimonio: "PAT-002",
      descricao: "Furadeira de impacto",
      tipo: "FERRAMENTA",
    });
  });

  it("alocacaoConverteResponsavelParaNumeroEObservacaoVaziaParaNull", () => {
    expect(
      paraCorpoAlocacao({ ...ALOCACAO_VALIDA, observacao: "   " }),
    ).toEqual({
      responsavelId: 2,
      dataPrevistaDevolucao: "2026-12-10",
      observacao: null,
    });
  });

  it("transferenciaIncluiAObraDeDestino", () => {
    expect(paraCorpoTransferencia(ALOCACAO_VALIDA)).toMatchObject({
      obraDestinoId: 5,
      responsavelId: 2,
    });
  });

  it("devolucaoEProrrogacao", () => {
    expect(paraCorpoDevolucao("  Sem avarias ")).toEqual({
      observacao: "Sem avarias",
    });
    expect(paraCorpoDevolucao("")).toEqual({ observacao: null });
    expect(paraCorpoProrrogacao("2026-12-20")).toEqual({
      novaDataPrevista: "2026-12-20",
    });
  });
});

describe("validarAlocacao", () => {
  it("formularioValidoNaoTemErros", () => {
    expect(validarAlocacao(ALOCACAO_VALIDA, HOJE)).toEqual({});
  });

  it("exigeEquipamentoResponsavelEData", () => {
    const erros = validarAlocacao(formularioAlocacaoInicial(), HOJE);
    expect(Object.keys(erros).sort()).toEqual([
      "dataPrevistaDevolucao",
      "equipamentoId",
      "responsavelId",
    ]);
  });

  it("rejeitaDataAnteriorAHojeMasAceitaHoje", () => {
    const passada = validarAlocacao(
      { ...ALOCACAO_VALIDA, dataPrevistaDevolucao: "2026-11-27" },
      HOJE,
    );
    expect(passada.dataPrevistaDevolucao).toBe(
      "A data não pode ser anterior a hoje.",
    );
    expect(
      validarAlocacao(
        { ...ALOCACAO_VALIDA, dataPrevistaDevolucao: HOJE },
        HOJE,
      ),
    ).toEqual({});
  });

  it("rejeitaResponsavelQueNaoEIdValido", () => {
    expect(
      validarAlocacao({ ...ALOCACAO_VALIDA, responsavelId: "abc" }, HOJE)
        .responsavelId,
    ).toBeDefined();
    expect(
      validarAlocacao({ ...ALOCACAO_VALIDA, responsavelId: "-3" }, HOJE)
        .responsavelId,
    ).toBeDefined();
  });
});

describe("validarTransferencia", () => {
  it("rejeitaTransferirParaAMesmaObra", () => {
    const erros = validarTransferencia(
      { ...ALOCACAO_VALIDA, obraDestinoId: "4" },
      4,
      HOJE,
    );
    expect(erros.obraDestinoId).toBe("Escolha uma obra diferente da atual.");
  });

  it("exigeObraDeDestino", () => {
    const erros = validarTransferencia(
      { ...ALOCACAO_VALIDA, obraDestinoId: SEM_SELECAO },
      4,
      HOJE,
    );
    expect(erros.obraDestinoId).toBe("Selecione a obra de destino.");
  });

  it("formularioValidoNaoTemErros", () => {
    expect(validarTransferencia(ALOCACAO_VALIDA, 4, HOJE)).toEqual({});
  });
});

describe("validarProrrogacao", () => {
  it("exigeDataPosteriorAPrevistaAtual", () => {
    expect(validarProrrogacao("", "2026-12-10").novaDataPrevista).toBeDefined();
    expect(
      validarProrrogacao("2026-12-10", "2026-12-10").novaDataPrevista,
    ).toMatch(/posterior/);
    expect(validarProrrogacao("2026-12-11", "2026-12-10")).toEqual({});
  });
});

describe("exibição", () => {
  it("situacaoDaAlocacao", () => {
    expect(situacaoDaAlocacao(ALOCACOES[0])).toEqual({
      rotulo: "No prazo",
      tom: "verde",
    });
    expect(situacaoDaAlocacao(ALOCACOES[1])).toEqual({
      rotulo: "Atrasada",
      tom: "vermelho",
    });
    expect(situacaoDaAlocacao(ALOCACOES[2])).toEqual({
      rotulo: "Encerrada",
      tom: "cinza",
    });
  });

  it("contaApenasAsAtrasadas", () => {
    expect(contarAtrasadas(ALOCACOES)).toBe(1);
  });

  it("nomesComFallbackQuandoNaoEncontrados", () => {
    const equipe = indexarPor(EQUIPE, "usuarioId");
    const obras = indexarPor(OBRAS, "id");
    expect(rotuloResponsavel(equipe, 2)).toBe("Maria Souza");
    expect(rotuloResponsavel(equipe, 99)).toBe("Usuário #99");
    expect(rotuloObra(obras, 4)).toBe("Edifício Horizon Prime");
    expect(rotuloObra(obras, 99)).toBe("Obra #99");
  });

  it("opcoesComOItemSelecioneSempreNoInicio", () => {
    expect(
      Object.keys(
        opcoesDeMembros([{ usuarioId: 9, nome: "Ana", cargos: [] }, EQUIPE[0]]),
      )[0],
    ).toBe(SEM_SELECAO);
    expect(Object.keys(opcoesDeEquipamentos(EQUIPAMENTOS))[0]).toBe(
      SEM_SELECAO,
    );
  });

  it("opcoesDeMembrosMostramOsCargos", () => {
    expect(opcoesDeMembros(EQUIPE)[2]).toBe("Maria Souza · Mestre de Obras");
    expect(opcoesDeMembros(EQUIPE)[3]).toBe("Carlos Lima");
  });

  it("opcoesDeObrasExcluemAObraAtual", () => {
    const opcoes = opcoesDeObras(OBRAS, 4);
    expect(opcoes[4]).toBeUndefined();
    expect(opcoes[5]).toBe("Galpão Logístico");
  });

  it("opcoesDeEquipamentosAvisamCarregandoEListaVazia", () => {
    expect(opcoesDeEquipamentos(null)[SEM_SELECAO]).toBe("Carregando...");
    expect(opcoesDeEquipamentos([])[SEM_SELECAO]).toBe(
      "Nenhum equipamento disponível",
    );
    expect(opcoesDeEquipamentos(EQUIPAMENTOS)[13]).toBe(
      "PAT-002 — Furadeira de impacto",
    );
  });
});
