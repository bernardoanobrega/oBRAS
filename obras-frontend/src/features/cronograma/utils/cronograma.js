// Rótulos e tons de exibição. A classificação (EM_DIA, ATRASADA...) é calculada pelo backend.
export const SITUACOES = {
  CONCLUIDA: { rotulo: 'Concluída', tom: 'verde' },
  EM_DIA: { rotulo: 'Em dia', tom: 'verde' },
  ATRASADA: { rotulo: 'Atrasada', tom: 'vermelho' },
  NAO_INICIADA: { rotulo: 'Não iniciada', tom: 'cinza' },
  CANCELADA: { rotulo: 'Cancelada', tom: 'cinza' },
};

export const STATUS_CRONOGRAMA = {
  VAZIO: { rotulo: 'Vazio', tom: 'cinza' },
  PLANEJADO: { rotulo: 'Planejado', tom: 'azul' },
  EM_ANDAMENTO: { rotulo: 'Em andamento', tom: 'verde' },
  CONCLUIDO: { rotulo: 'Concluído', tom: 'verde' },
  CANCELADO: { rotulo: 'Cancelado', tom: 'cinza' },
};

export const STATUS_MEDICAO = {
  AGUARDANDO_VALIDACAO: { rotulo: 'Aguardando validação', tom: 'amarelo' },
  APROVADA: { rotulo: 'Aprovada', tom: 'verde' },
  REJEITADA: { rotulo: 'Rejeitada', tom: 'vermelho' },
};

// Filtros da lista de medições: TODAS ou um dos status acima.
export const FILTROS_MEDICAO = {
  TODAS: 'Todas',
  AGUARDANDO_VALIDACAO: 'Aguardando',
  APROVADA: 'Aprovadas',
  REJEITADA: 'Rejeitadas',
};

const DESCONHECIDO = { rotulo: '—', tom: 'cinza' };

export const situacao = (codigo) => SITUACOES[codigo] ?? DESCONHECIDO;
export const statusCronograma = (codigo) => STATUS_CRONOGRAMA[codigo] ?? DESCONHECIDO;

export const LIMITE_LINHAS_INICIAL = 6;
export const LIMITE_ATRASADAS_CRITICO = 3;
const DIAS_JANELA_PERIODO = 30;
const LARGURA_MINIMA_BARRA = 2;
const MS_POR_DIA = 86_400_000;

export const PERIODOS = [
  { valor: 'TODO', rotulo: 'Período' },
  { valor: 'MES', rotulo: 'Período · Este mês' },
  { valor: 'PROXIMOS_30', rotulo: 'Período · Próximos 30 dias' },
  { valor: 'ULTIMOS_30', rotulo: 'Período · Últimos 30 dias' },
];

// ===== Texto e formatação =====

export const pluralizar = (quantidade, singular, plural) =>
  `${quantidade} ${quantidade === 1 ? singular : plural}`;

export const limitarPercentual = (valor) => Math.min(100, Math.max(0, Number(valor) || 0));

export const formatarPercentualInteiro = (valor) => `${Math.round(limitarPercentual(valor))}%`;

export function formatarDataCurta(iso) {
  if (!iso) return '—';
  const [ano, mes, dia] = String(iso).split('-');
  return ano && mes && dia ? `${dia}/${mes}/${ano.slice(2)}` : '—';
}

export const paraDecimal = (texto) => {
  const valor = String(texto ?? '')
    .trim()
    .replace(',', '.');
  return valor === '' ? null : valor;
};

export const rotuloObra = (obraId, obras = []) =>
  obras.find((obra) => obra.id === obraId)?.nome ?? `Obra #${obraId}`;

const normalizar = (texto) =>
  String(texto ?? '')
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .toLowerCase();

// ===== Datas (ISO yyyy-mm-dd; comparáveis como texto) =====

const doisDigitos = (numero) => String(numero).padStart(2, '0');
const paraMs = (iso) => Date.parse(`${iso}T00:00:00Z`);

export const hojeIso = (agora = new Date()) =>
  `${agora.getFullYear()}-${doisDigitos(agora.getMonth() + 1)}-${doisDigitos(agora.getDate())}`;

export const adicionarDias = (iso, dias) =>
  new Date(paraMs(iso) + dias * MS_POR_DIA).toISOString().slice(0, 10);

/** Intervalo */
export function janelaDoPeriodo(periodo, hoje) {
  switch (periodo) {
    case 'MES': {
      const [ano, mes] = hoje.split('-').map(Number);
      const ultimoDia = new Date(Date.UTC(ano, mes, 0)).getUTCDate();
      return {
        inicio: `${ano}-${doisDigitos(mes)}-01`,
        fim: `${ano}-${doisDigitos(mes)}-${doisDigitos(ultimoDia)}`,
      };
    }
    case 'PROXIMOS_30':
      return { inicio: hoje, fim: adicionarDias(hoje, DIAS_JANELA_PERIODO) };
    case 'ULTIMOS_30':
      return { inicio: adicionarDias(hoje, -DIAS_JANELA_PERIODO), fim: hoje };
    default:
      return null;
  }
}

// ===== Filtros =====

export function filtrarFases(fases, { busca = '', periodo = 'TODO', faseId = '' }, hoje) {
  const termo = normalizar(busca.trim());
  const janela = janelaDoPeriodo(periodo, hoje);
  return fases.filter((fase) => {
    if (faseId !== '' && String(fase.id) !== String(faseId)) return false;
    if (termo && !normalizar(`${fase.codigo} ${fase.nome}`).includes(termo)) return false;
    if (janela && (fase.inicioPrevisto > janela.fim || fase.fimPrevisto < janela.inicio)) {
      return false;
    }
    return true;
  });
}

// ===== Linha do tempo =====

export function limitesDaLinhaDoTempo(fases) {
  if (fases.length === 0) return null;
  return {
    inicio: Math.min(...fases.map((fase) => paraMs(fase.inicioPrevisto))),
    fim: Math.max(...fases.map((fase) => paraMs(fase.fimPrevisto))),
  };
}

export function posicaoNaLinhaDoTempo(fase, limites) {
  if (!limites) return { esquerda: 0, largura: 100 };
  const total = limites.fim + MS_POR_DIA - limites.inicio;
  const inicio = paraMs(fase.inicioPrevisto);
  const fim = paraMs(fase.fimPrevisto) + MS_POR_DIA;
  const largura = Math.max(LARGURA_MINIMA_BARRA, ((fim - inicio) / total) * 100);
  const esquerda = Math.min(((inicio - limites.inicio) / total) * 100, 100 - largura);
  return { esquerda, largura };
}

// ===== Regras de exibição de ações =====

export const faseEncerrada = (fase) => fase.status === 'CONCLUIDA' || fase.status === 'CANCELADA';
export const podeRegistrarAvanco = (fase) => !faseEncerrada(fase);
export const podeConcluir = (fase) => fase.status === 'EM_ANDAMENTO' && fase.percentualConcluido >= 100;
export const podeRemover = (fase) => fase.status === 'NAO_INICIADA';
export const cronogramaEditavel = (cronograma) =>
  cronograma.status !== 'CONCLUIDO' && cronograma.status !== 'CANCELADO';

export const proximaOrdem = (fases) =>
  fases.reduce((maior, fase) => Math.max(maior, fase.ordem), 0) + 1;

export function diasDeDesvio(fase) {
  const atrasada = fase.situacao === 'ATRASADA';
  const concluidaComAtraso = fase.situacao === 'CONCLUIDA' && fase.desvioDias > 0;
  return atrasada || concluidaComAtraso ? fase.desvioDias : null;
}

export function severidadeAtrasos(quantidade) {
  if (quantidade <= 0) return { rotulo: 'Em dia', tom: 'verde' };
  if (quantidade < LIMITE_ATRASADAS_CRITICO) return { rotulo: 'Atenção', tom: 'amarelo' };
  return { rotulo: 'Crítico', tom: 'vermelho' };
}

// ===== Marcos =====

export function derivarMarcos(fases, hoje) {
  const ativas = fases.filter((fase) => fase.status !== 'CANCELADA');
  if (ativas.length === 0) return [];

  const inicioPrevisto = ativas.map((fase) => fase.inicioPrevisto).sort()[0];
  const inicioReal = ativas.map((fase) => fase.inicioReal).filter(Boolean).sort()[0];
  let estadoInicial = 'PENDENTE';
  if (inicioReal) estadoInicial = 'CONCLUIDO';
  else if (hoje > inicioPrevisto) estadoInicial = 'ATRASADO';

  const marcoInicial = {
    id: 'inicio',
    rotulo: 'Obra iniciada',
    data: inicioReal ?? inicioPrevisto,
    estado: estadoInicial,
  };

  const estadoDaFase = { CONCLUIDA: 'CONCLUIDO', ATRASADA: 'ATRASADO' };
  const marcosDasFases = ativas.map((fase) => ({
    id: `fase-${fase.id}`,
    rotulo: `${fase.nome} concluída`,
    data: fase.fimReal ?? fase.fimPrevisto,
    estado: estadoDaFase[fase.situacao] ?? 'PENDENTE',
  }));

  return [marcoInicial, ...marcosDasFases].sort((a, b) => a.data.localeCompare(b.data));
}

export const resumirMarcos = (marcos) => ({
  total: marcos.length,
  concluidos: marcos.filter((marco) => marco.estado === 'CONCLUIDO').length,
});

// ===== Medições =====

export const statusMedicao = (codigo) => STATUS_MEDICAO[codigo] ?? DESCONHECIDO;

/** Fase cancelada não recebe medição (regra do backend, repetida só para esconder a ação). */
export const podeAferirMedicao = (fase) => fase.status !== 'CANCELADA';

export const filtrarMedicoes = (medicoes, filtro) =>
  filtro === 'TODAS' ? medicoes : medicoes.filter(({ status }) => status === filtro);

export const contarPendentes = (medicoes) =>
  medicoes.filter(({ status }) => status === 'AGUARDANDO_VALIDACAO').length;

const quantidade = new Intl.NumberFormat('pt-BR', { maximumFractionDigits: 3 });

export const formatarQuantidade = (valor, unidade) =>
  `${quantidade.format(Number(valor) || 0)} ${unidade ?? ''}`.trim();
