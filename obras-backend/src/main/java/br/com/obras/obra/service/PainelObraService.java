package br.com.obras.obra.service;

import br.com.obras.diario.dto.DiarioDto;
import br.com.obras.diario.dto.DiarioResumoDto;
import br.com.obras.diario.dto.FotoDto;
import br.com.obras.diario.dto.OcorrenciaDto;
import br.com.obras.diario.service.DiarioService;
import br.com.obras.obra.dto.EquipeMembroDto;
import br.com.obras.obra.dto.ObraDto;
import br.com.obras.obra.dto.PainelObraDto;
import br.com.obras.obra.dto.PainelObraDto.ClimaDto;
import br.com.obras.obra.dto.PainelObraDto.KpisDto;
import br.com.obras.obra.dto.PainelObraDto.MaoDeObraDto;
import br.com.obras.shared.port.AvancoFisicoPainelPort;
import br.com.obras.shared.port.OrcamentoPainelPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

@Service
public class PainelObraService {
    private final ObraService obras;
    private final DiarioService diarios;
    private final Clock clock;
    private final Optional<AvancoFisicoPainelPort> avancoFisico;
    private final Optional<OrcamentoPainelPort> orcamento;

    public PainelObraService(ObraService obras, DiarioService diarios, Clock clock,
                             Optional<AvancoFisicoPainelPort> avancoFisico,
                             Optional<OrcamentoPainelPort> orcamento) {
        this.obras = obras;
        this.diarios = diarios;
        this.clock = clock;
        this.avancoFisico = avancoFisico;
        this.orcamento = orcamento;
    }

    @Transactional(readOnly = true)
    public PainelObraDto painel(Long obraId) {
        ObraDto obra = obras.buscar(obraId);
        List<EquipeMembroDto> equipe = obras.equipe(obraId);
        LocalDate hoje = LocalDate.now(clock);
        List<DiarioResumoDto> resumos = diarios.listar(obraId);

        Optional<DiarioDto> diarioHoje = resumos.stream()
            .filter(r -> hoje.equals(r.data()))
            .findFirst()
            .map(r -> diarios.buscar(obraId, r.id()));

        if (diarioHoje.isEmpty()) {
            return new PainelObraDto(
                obra, ClimaDto.ausente(), kpis(obraId), equipe,
                MaoDeObraDto.de(equipe.size(), 0, null),
                List.of(), List.of()
            );
        }

        DiarioDto diario = diarioHoje.get();
        int presentesHoje = tamanho(diario.equipePresente());
        Integer vsOntem = vsOntem(obraId, resumos, hoje, presentesHoje);

        List<OcorrenciaDto> ocorrencias = diario.ocorrencias() == null ? List.of() : diario.ocorrencias();
        List<FotoDto> fotos = ocorrencias.stream()
            .flatMap(o -> o.fotos() == null ? Stream.<FotoDto>empty() : o.fotos().stream())
            .toList();

        return new PainelObraDto(
            obra,
            new ClimaDto(diario.data(), diario.clima()),
            kpis(obraId),
            equipe,
            MaoDeObraDto.de(equipe.size(), presentesHoje, vsOntem),
            ocorrencias,
            fotos
        );
    }

    private KpisDto kpis(Long obraId) {
        AvancoFisicoPainelPort.Resumo avanco = this.avancoFisico
            .flatMap(port -> port.resumoDaObra(obraId))
            .orElse(null);
        OrcamentoPainelPort.Resumo orcamento = this.orcamento
            .flatMap(port -> port.resumoDaObra(obraId))
            .orElse(null);

        BigDecimal avancoRealizado = avanco == null ? null : avanco.avancoRealizado();
        BigDecimal avancoPrevisto = avanco == null ? null : avanco.avancoPrevisto();
        BigDecimal spi = avanco == null ? null : avanco.spi();
        BigDecimal orcamentoTotal = orcamento == null ? null : orcamento.orcamentoTotal();
        BigDecimal executado = orcamento == null ? null : orcamento.executado();
        BigDecimal limiteAlerta = orcamento == null ? null : orcamento.limiteAlerta();

        boolean todosReais = Stream.of(avancoRealizado, avancoPrevisto, spi,
            orcamentoTotal, executado, limiteAlerta)
            .allMatch(Objects::nonNull);

        return KpisDto.de(avancoRealizado, avancoPrevisto, spi,
            orcamentoTotal, executado, limiteAlerta, todosReais);
    }

    /** Diário ativo imediatamente anterior a hoje (não D-1 literal). */
    private Integer vsOntem(Long obraId, List<DiarioResumoDto> resumos, LocalDate hoje, int presentesHoje) {
        return resumos.stream()
            .filter(r -> r.data().isBefore(hoje))
            .max(Comparator.comparing(DiarioResumoDto::data))
            .map(r -> presentesHoje - tamanho(diarios.buscar(obraId, r.id()).equipePresente()))
            .orElse(null);
    }

    private static int tamanho(List<?> lista) {
        return lista == null ? 0 : lista.size();
    }
}