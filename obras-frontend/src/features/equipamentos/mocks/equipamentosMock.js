// Formas estáveis devolvidas pelo backend (EquipamentoDto, AlocacaoEquipamentoDto, EquipeMembroDto,
// ObraDto e ApiError). Usado só nos testes: a tela consome a API real.
// Sem componentes, sem URLs externas.

export const EQUIPAMENTOS = [
  {
    id: 12,
    codigoPatrimonio: "PAT-001",
    descricao: "Betoneira 400L",
    tipo: "MAQUINA",
    status: "ALOCADO",
  },
  {
    id: 13,
    codigoPatrimonio: "PAT-002",
    descricao: "Furadeira de impacto",
    tipo: "FERRAMENTA",
    status: "DISPONIVEL",
  },
  {
    id: 14,
    codigoPatrimonio: "PAT-003",
    descricao: "Andaime fachadeiro",
    tipo: "OUTRO",
    status: "INATIVO",
  },
];

export const PAGINA_EQUIPAMENTOS = {
  content: EQUIPAMENTOS,
  totalElements: 3,
  totalPages: 1,
  number: 0,
  size: 20,
};

export const ALOCACOES = [
  {
    id: 31,
    equipamentoId: 12,
    codigoPatrimonio: "PAT-001",
    obraId: 4,
    responsavelId: 2,
    dataInicio: "2026-11-20",
    dataPrevistaDevolucao: "2026-12-10",
    dataFim: null,
    observacao: "Fundação do bloco A",
    observacaoDevolucao: null,
    estaAtiva: true,
    estaAtrasada: false,
  },
  {
    id: 32,
    equipamentoId: 15,
    codigoPatrimonio: "PAT-004",
    obraId: 4,
    responsavelId: 3,
    dataInicio: "2026-11-01",
    dataPrevistaDevolucao: "2026-11-15",
    dataFim: null,
    observacao: null,
    observacaoDevolucao: null,
    estaAtiva: true,
    estaAtrasada: true,
  },
  {
    id: 30,
    equipamentoId: 12,
    codigoPatrimonio: "PAT-001",
    obraId: 5,
    responsavelId: 2,
    dataInicio: "2026-10-01",
    dataPrevistaDevolucao: "2026-10-20",
    dataFim: "2026-10-18",
    observacao: null,
    observacaoDevolucao: "Sem avarias",
    estaAtiva: false,
    estaAtrasada: false,
  },
];

export const EQUIPE = [
  {
    usuarioId: 2,
    nome: "Maria Souza",
    cargos: ["Mestre de Obras"],
    dataInicio: "2026-01-10",
  },
  { usuarioId: 3, nome: "Carlos Lima", cargos: [], dataInicio: "2026-02-01" },
];

export const OBRAS = [
  { id: 4, nome: "Edifício Horizon Prime" },
  { id: 5, nome: "Galpão Logístico" },
];

export const ERRO_422 = {
  status: 422,
  mensagem: "Equipamento já está alocado.",
  campos: [],
  timestamp: "2026-11-28T12:00:00Z",
};
