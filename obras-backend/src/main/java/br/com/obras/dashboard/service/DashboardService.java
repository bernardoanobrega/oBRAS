package br.com.obras.dashboard.service;

import br.com.obras.cronograma.domain.enums.StatusCronograma;
import br.com.obras.cronograma.dto.CronogramaDto;
import br.com.obras.cronograma.dto.FaseDto;
import br.com.obras.cronograma.dto.IndicadoresCronogramaDto;
import br.com.obras.cronograma.service.CronogramaService;
import br.com.obras.dashboard.domain.Alerta;
import br.com.obras.dashboard.domain.IndicadoresCarteira;
import br.com.obras.dashboard.domain.SituacaoObra;
import br.com.obras.dashboard.domain.TipoAlerta;
import br.com.obras.dashboard.dto.AlertaDetalheDto;
import br.com.obras.dashboard.dto.AlertaDto;
import br.com.obras.dashboard.dto.DashboardDto;
import br.com.obras.dashboard.dto.ItemRelacionadoDto;
import br.com.obras.dashboard.dto.ObraIndicadoresDto;
import br.com.obras.dashboard.dto.ResumoDashboardDto;
import br.com.obras.dashboard.dto.ValorDto;
import br.com.obras.equipamento.dto.AlocacaoEquipamentoDto;
import br.com.obras.equipamento.service.AlocacaoEquipamentoService;
import br.com.obras.estoque.domain.SituacaoSaldo;
import br.com.obras.estoque.dto.SaldoDto;
import br.com.obras.estoque.service.EstoqueService;
import br.com.obras.obra.dto.ObraDto;
import br.com.obras.obra.service.ObraService;
import br.com.obras.orcamento.domain.SaudeFinanceira;
import br.com.obras.orcamento.domain.StatusOrcamento;
import br.com.obras.orcamento.dto.IndicadorSaudeFinanceiraDto;
import br.com.obras.orcamento.dto.ItemOrcadoDto;
import br.com.obras.orcamento.dto.OrcamentoDto;
import br.com.obras.orcamento.service.OrcamentoService;
import br.com.obras.shared.exception.RecursoNaoEncontradoException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * Dashboard multi-obras (UC03). Somente leitura: consulta os services públicos dos módulos e aplica as
 * regras de alerta do domínio do dashboard.
 */
@Service
public class DashboardService {
    private static final Set<StatusCronograma> CRONOGRAMAS_SEM_INDICADOR =
            Set.of(StatusCronograma.VAZIO, StatusCronograma.CANCELADO);
    private static final String SEPARADOR_TITULO = " — ";

    private final ObraService obras;
    private final OrcamentoService orcamentos;
    private final CronogramaService cronogramas;
    private final EstoqueService estoque;
    private final AlocacaoEquipamentoService equipamentos;

    public DashboardService(ObraService obras, OrcamentoService orcamentos, CronogramaService cronogramas,
                            EstoqueService estoque, AlocacaoEquipamentoService equipamentos) {
        this.obras = obras;
        this.orcamentos = orcamentos;
        this.cronogramas = cronogramas;
        this.estoque = estoque;
        this.equipamentos = equipamentos;
    }

    /** RF-09 a RF-12: indicadores das obras visíveis ao usuário e alertas, críticos primeiro. */
    @Transactional(readOnly = true)
    public DashboardDto consolidar() {
        List<SituacaoObra> situacoes = obras.listar().stream().map(obra -> levantar(obra).situacao()).toList();
        List<Alerta> alertas = situacoes.stream()
                .flatMap(situacao -> situacao.avaliarAlertas().stream())
                .sorted(Comparator.comparing(Alerta::nivel))
                .toList();
        return new DashboardDto(ResumoDashboardDto.de(IndicadoresCarteira.consolidar(situacoes, alertas)),
                situacoes.stream().map(ObraIndicadoresDto::de).toList(),
                alertas.stream().map(AlertaDto::de).toList());
    }

    /** RF-13: detalhe de um alerta ainda vigente, com os dados consolidados da obra e os itens que o geraram. */
    @Transactional(readOnly = true)
    public AlertaDetalheDto detalharAlerta(Long obraId, TipoAlerta tipo) {
        ObraDto obra = obras.listar().stream()
                .filter(visivel -> visivel.id().equals(obraId))
                .findFirst()
                .orElseThrow(() -> new RecursoNaoEncontradoException("Obra", obraId));
        Levantamento levantamento = levantar(obra);
        Alerta alerta = levantamento.situacao().avaliarAlertas().stream()
                .filter(vigente -> vigente.tipo() == tipo)
                .findFirst()
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "A obra %d não tem mais o alerta %s".formatted(obraId, tipo.getTitulo())));
        return new AlertaDetalheDto(AlertaDto.de(alerta), ObraIndicadoresDto.de(levantamento.situacao()),
                itensRelacionados(levantamento, tipo));
    }

    private Levantamento levantar(ObraDto obra) {
        OrcamentoDto orcamento = orcamentos.buscarPorObraOpcional(obra.id())
                .filter(vigente -> vigente.status() != StatusOrcamento.CANCELADO)
                .orElse(null);
        CronogramaDto cronograma = cronogramas.buscarPorObraOpcional(obra.id())
                .filter(vigente -> !CRONOGRAMAS_SEM_INDICADOR.contains(vigente.status()))
                .orElse(null);
        List<SaldoDto> saldos = estoque.consultarSaldos(obra.id(), null);
        List<AlocacaoEquipamentoDto> alocacoes = equipamentos.listarAtivasDaObra(obra.id());
        return new Levantamento(orcamento, cronograma, saldos, alocacoes,
                situacao(obra, orcamento, cronograma, saldos, alocacoes));
    }

    private static SituacaoObra situacao(ObraDto obra, OrcamentoDto orcamento, CronogramaDto cronograma,
                                         List<SaldoDto> saldos, List<AlocacaoEquipamentoDto> alocacoes) {
        IndicadorSaudeFinanceiraDto financeiro = orcamento == null ? null : orcamento.indicadores();
        IndicadoresCronogramaDto prazo = cronograma == null ? null : cronograma.indicadores();
        int devolucoesAtrasadas = (int) alocacoes.stream().filter(AlocacaoEquipamentoDto::estaAtrasada).count();
        return new SituacaoObra(obra.id(), obra.nome(), obra.status(),
                financeiro == null ? null : financeiro.totalOrcado(),
                financeiro == null ? null : financeiro.totalRealizado(),
                financeiro == null ? null : financeiro.percentualExecutado(),
                financeiro == null ? null : financeiro.saude().name(),
                prazo == null ? null : prazo.percentualGeral(),
                prazo == null ? null : prazo.percentualPlanejado(),
                prazo == null ? null : prazo.desvioPrazoDias(),
                prazo == null ? null : prazo.atrasadas(),
                contarSaldos(saldos, SituacaoSaldo.ESGOTADO),
                contarSaldos(saldos, SituacaoSaldo.ALERTA_MINIMO),
                devolucoesAtrasadas);
    }

    private static int contarSaldos(List<SaldoDto> saldos, SituacaoSaldo situacao) {
        return (int) saldos.stream().filter(saldo -> saldo.situacao() == situacao).count();
    }

    private List<ItemRelacionadoDto> itensRelacionados(Levantamento levantamento, TipoAlerta tipo) {
        return switch (tipo) {
            case ORCAMENTO_ESTOURADO, ORCAMENTO_EM_ATENCAO -> itensOrcamentoForaDoPlano(levantamento.orcamento());
            case PRAZO_EM_ATRASO, FASES_ATRASADAS -> fasesAtrasadas(levantamento.cronograma());
            case MATERIAL_ESGOTADO -> materiais(levantamento.saldos(), SituacaoSaldo.ESGOTADO);
            case MATERIAL_ABAIXO_MINIMO -> materiais(levantamento.saldos(), SituacaoSaldo.ALERTA_MINIMO);
            case DEVOLUCAO_ATRASADA -> devolucoesAtrasadas(levantamento.alocacoes());
            case OBRA_PARALISADA -> List.of();
        };
    }

    private static List<ItemRelacionadoDto> itensOrcamentoForaDoPlano(OrcamentoDto orcamento) {
        return orcamento.itens().stream()
                .filter(item -> item.saude() != SaudeFinanceira.SAUDAVEL)
                .sorted(Comparator.comparing(ItemOrcadoDto::percentualExecutado,
                        Comparator.nullsLast(Comparator.<BigDecimal>reverseOrder())))
                .map(item -> new ItemRelacionadoDto(item.codigo() + SEPARADOR_TITULO + item.descricao(), List.of(
                        ValorDto.moeda("Orçado", item.valorOrcado()),
                        ValorDto.moeda("Realizado", item.totalRealizado()),
                        ValorDto.percentual("Executado", item.percentualExecutado()))))
                .toList();
    }

    private List<ItemRelacionadoDto> fasesAtrasadas(CronogramaDto cronograma) {
        return cronogramas.listarFasesAtrasadas(cronograma.obraId(), LocalDate.now()).stream()
                .map(DashboardService::itemFase)
                .toList();
    }

    private static ItemRelacionadoDto itemFase(FaseDto fase) {
        return new ItemRelacionadoDto(fase.codigo() + SEPARADOR_TITULO + fase.nome(), List.of(
                ValorDto.data("Término previsto", fase.fimPrevisto()),
                ValorDto.percentual("Concluído", fase.percentualConcluido()),
                ValorDto.dias("Desvio", fase.desvioDias())));
    }

    private static List<ItemRelacionadoDto> materiais(List<SaldoDto> saldos, SituacaoSaldo situacao) {
        return saldos.stream()
                .filter(saldo -> saldo.situacao() == situacao)
                .map(saldo -> new ItemRelacionadoDto(saldo.materialNome(), List.of(
                        ValorDto.quantidade("Saldo atual", saldo.quantidadeAtual(), saldo.unidadeMedida()),
                        ValorDto.quantidade("Mínimo", saldo.quantidadeMinima(), saldo.unidadeMedida()))))
                .toList();
    }

    private static List<ItemRelacionadoDto> devolucoesAtrasadas(List<AlocacaoEquipamentoDto> alocacoes) {
        return alocacoes.stream()
                .filter(AlocacaoEquipamentoDto::estaAtrasada)
                .map(alocacao -> new ItemRelacionadoDto(alocacao.codigoPatrimonio(), List.of(
                        ValorDto.data("Alocado em", alocacao.dataInicio()),
                        ValorDto.data("Devolução prevista", alocacao.dataPrevistaDevolucao()))))
                .toList();
    }

    /** Dados lidos dos módulos para uma obra; orçamento e cronograma são nulos quando a obra não os tem. */
    private record Levantamento(OrcamentoDto orcamento, CronogramaDto cronograma, List<SaldoDto> saldos,
                                List<AlocacaoEquipamentoDto> alocacoes, SituacaoObra situacao) {
    }
}
