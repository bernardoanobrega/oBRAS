// Regras de apresentação e validação do módulo de equipamentos. Os limites espelham o backend.

export const TIPOS = {
  MAQUINA: "Máquina",
  FERRAMENTA: "Ferramenta",
  OUTRO: "Outro",
};
export const STATUS = {
  DISPONIVEL: "Disponível",
  ALOCADO: "Alocado",
  INATIVO: "Inativo",
};

export const TAMANHO_PAGINA = 20;

// Chave do item "Selecione..." dos selects de id. Chave numérica sempre vem primeiro na lista.
export const SEM_SELECAO = "0";

const LIMITE_CODIGO = 50;
const LIMITE_DESCRICAO = 300;
const LIMITE_OBSERVACAO = 1000;

const TONS_STATUS = { DISPONIVEL: "verde", ALOCADO: "azul", INATIVO: "cinza" };

export const rotuloTipo = (tipo) => TIPOS[tipo] ?? tipo ?? "—";
export const rotuloStatus = (status) => STATUS[status] ?? status ?? "—";
export const tomDoStatus = (status) => TONS_STATUS[status] ?? "cinza";

/** Data local no formato ISO (yyyy-mm-dd), sem deslocamento de fuso. */
export function hojeIso(agora = new Date()) {
  const mes = String(agora.getMonth() + 1).padStart(2, "0");
  const dia = String(agora.getDate()).padStart(2, "0");
  return `${agora.getFullYear()}-${mes}-${dia}`;
}

export function diaSeguinteIso(iso) {
  const [ano, mes, dia] = iso.split("-").map(Number);
  return new Date(Date.UTC(ano, mes - 1, dia + 1)).toISOString().slice(0, 10);
}

const vazio = (valor) => !valor || valor === SEM_SELECAO;

// ---------- cadastro ----------

export const formularioEquipamentoInicial = (equipamento) => ({
  codigoPatrimonio: equipamento?.codigoPatrimonio ?? "",
  descricao: equipamento?.descricao ?? "",
  tipo: equipamento?.tipo ?? "MAQUINA",
});

export function validarEquipamento(form, { edicao = false } = {}) {
  const erros = {};
  const codigo = form.codigoPatrimonio.trim();
  const descricao = form.descricao.trim();

  if (!edicao) {
    if (!codigo) erros.codigoPatrimonio = "Informe o código de patrimônio.";
    else if (codigo.length > LIMITE_CODIGO) {
      erros.codigoPatrimonio = `Máximo de ${LIMITE_CODIGO} caracteres.`;
    }
  }
  if (!descricao) erros.descricao = "Informe a descrição.";
  else if (descricao.length > LIMITE_DESCRICAO) {
    erros.descricao = `Máximo de ${LIMITE_DESCRICAO} caracteres.`;
  }
  if (!TIPOS[form.tipo]) erros.tipo = "Selecione o tipo.";
  return erros;
}

export const paraCorpoEquipamento = (form) => ({
  codigoPatrimonio: form.codigoPatrimonio.trim(),
  descricao: form.descricao.trim(),
  tipo: form.tipo,
});

export const paraCorpoEdicaoEquipamento = (form) => ({
  descricao: form.descricao.trim(),
  tipo: form.tipo,
});

// ---------- alocação, transferência, devolução e prorrogação ----------

export const formularioAlocacaoInicial = () => ({
  equipamentoId: SEM_SELECAO,
  obraDestinoId: SEM_SELECAO,
  responsavelId: SEM_SELECAO,
  dataPrevistaDevolucao: "",
  observacao: "",
});

function errosDaAlocacao(form, hoje) {
  const erros = {};
  const responsavel = Number(form.responsavelId);
  if (
    vazio(form.responsavelId) ||
    !Number.isInteger(responsavel) ||
    responsavel <= 0
  ) {
    erros.responsavelId = "Informe o responsável.";
  }
  if (!form.dataPrevistaDevolucao) {
    erros.dataPrevistaDevolucao = "Informe a data prevista de devolução.";
  } else if (form.dataPrevistaDevolucao < hoje) {
    erros.dataPrevistaDevolucao = "A data não pode ser anterior a hoje.";
  }
  if (form.observacao.length > LIMITE_OBSERVACAO) {
    erros.observacao = `Máximo de ${LIMITE_OBSERVACAO} caracteres.`;
  }
  return erros;
}

export function validarAlocacao(form, hoje = hojeIso()) {
  const erros = errosDaAlocacao(form, hoje);
  if (vazio(form.equipamentoId))
    erros.equipamentoId = "Selecione o equipamento.";
  return erros;
}

export function validarTransferencia(form, obraAtualId, hoje = hojeIso()) {
  const erros = errosDaAlocacao(form, hoje);
  if (vazio(form.obraDestinoId)) {
    erros.obraDestinoId = "Selecione a obra de destino.";
  } else if (Number(form.obraDestinoId) === Number(obraAtualId)) {
    erros.obraDestinoId = "Escolha uma obra diferente da atual.";
  }
  return erros;
}

export const paraCorpoAlocacao = (form) => ({
  responsavelId: Number(form.responsavelId),
  dataPrevistaDevolucao: form.dataPrevistaDevolucao,
  observacao: form.observacao.trim() || null,
});

export const paraCorpoTransferencia = (form) => ({
  obraDestinoId: Number(form.obraDestinoId),
  ...paraCorpoAlocacao(form),
});

export const paraCorpoDevolucao = (observacao) => ({
  observacao: observacao.trim() || null,
});

export function validarProrrogacao(novaData, dataPrevistaAtual) {
  if (!novaData) return { novaDataPrevista: "Informe a nova data prevista." };
  if (dataPrevistaAtual && novaData <= dataPrevistaAtual) {
    return {
      novaDataPrevista: "A nova data deve ser posterior à data prevista atual.",
    };
  }
  return {};
}

export const paraCorpoProrrogacao = (novaData) => ({
  novaDataPrevista: novaData,
});

// ---------- exibição ----------

export function situacaoDaAlocacao(alocacao) {
  if (!alocacao.estaAtiva) return { rotulo: "Encerrada", tom: "cinza" };
  if (alocacao.estaAtrasada) return { rotulo: "Atrasada", tom: "vermelho" };
  return { rotulo: "No prazo", tom: "verde" };
}

export const contarAtrasadas = (alocacoes) =>
  alocacoes.filter((a) => a.estaAtrasada).length;

export function indexarPor(itens, chave) {
  return Object.fromEntries((itens ?? []).map((item) => [item[chave], item]));
}

export const rotuloResponsavel = (equipePorId, usuarioId) =>
  equipePorId[usuarioId]?.nome ?? `Usuário #${usuarioId}`;

export const rotuloObra = (obrasPorId, obraId) =>
  obrasPorId[obraId]?.nome ?? `Obra #${obraId}`;

export function opcoesDeMembros(membros) {
  const opcoes = { [SEM_SELECAO]: "Selecione o responsável" };
  membros.forEach((m) => {
    const cargos = m.cargos?.length ? ` · ${m.cargos.join(" / ")}` : "";
    opcoes[m.usuarioId] = `${m.nome}${cargos}`;
  });
  return opcoes;
}

export function opcoesDeObras(obras, obraAtualId) {
  const opcoes = { [SEM_SELECAO]: "Selecione a obra de destino" };
  obras
    .filter((o) => Number(o.id) !== Number(obraAtualId))
    .forEach((o) => {
      opcoes[o.id] = o.nome;
    });
  return opcoes;
}

export function opcoesDeEquipamentos(equipamentos) {
  const vazioNaLista = equipamentos?.length === 0;
  const rotuloInicial =
    equipamentos == null ? "Carregando..." : "Selecione o equipamento";
  const opcoes = {
    [SEM_SELECAO]: vazioNaLista
      ? "Nenhum equipamento disponível"
      : rotuloInicial,
  };
  (equipamentos ?? []).forEach((e) => {
    opcoes[e.id] = `${e.codigoPatrimonio} — ${e.descricao}`;
  });
  return opcoes;
}
