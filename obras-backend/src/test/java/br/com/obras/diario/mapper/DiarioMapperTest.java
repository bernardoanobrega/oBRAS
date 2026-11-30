package br.com.obras.diario.mapper;

import br.com.obras.auditoria.domain.Auditavel;
import br.com.obras.diario.domain.CategoriaOcorrencia;
import br.com.obras.diario.domain.Clima;
import br.com.obras.diario.domain.Ocorrencia;
import br.com.obras.diario.domain.Paralisacao;
import br.com.obras.diario.domain.RegistroDiario;
import br.com.obras.diario.domain.RegistroFotografico;
import br.com.obras.diario.dto.DiarioDto;
import br.com.obras.diario.dto.MembroDiarioDto;
import br.com.obras.diario.dto.OcorrenciaDto;
import br.com.obras.shared.port.AlocacaoResumo;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** O mapper só copia dados para os DTOs: sem banco, sem regra (ADR-16). */
class DiarioMapperTest {
    private static final LocalDateTime HORA = LocalDateTime.of(2026, 11, 18, 10, 0);

    private final DiarioMapper mapper = new DiarioMapper();
    private final Long obra = 2L;
    // ADR-21: o diário guarda só os ids das alocações; os nomes chegam resolvidos pelo service
    private final AlocacaoResumo bruno = new AlocacaoResumo(7L, 70L, "Bruno");
    private final AlocacaoResumo ana = new AlocacaoResumo(9L, 90L, "ana");
    private final Map<Long, AlocacaoResumo> pessoas = Map.of(7L, bruno, 9L, ana);

    @Test
    void mapperDiarioIncluiClimaEEquipe() {
        RegistroDiario diario = diario(100L, Set.of(bruno, ana));

        DiarioDto dto = mapper.paraDto(diario, List.of(), List.of(), pessoas);

        assertAll(
                () -> assertEquals(100L, dto.id()),
                () -> assertEquals(2L, dto.obraId()),
                () -> assertEquals("CHUVA_FRACA", dto.clima()),
                () -> assertEquals(List.of(
                        new MembroDiarioDto(9L, 90L, "ana"),
                        new MembroDiarioDto(7L, 70L, "Bruno")
                ), dto.equipePresente(), "equipe com nomes, em ordem alfabética sem diferenciar maiúsculas")
        );
    }

    @Test
    void mapperOcorrenciaIncluiCategoriaEAutor() {
        Ocorrencia ocorrencia = ocorrencia(200L, diario(100L, Set.of()), bruno);

        OcorrenciaDto dto = mapper.paraDto(ocorrencia, List.of(), pessoas);

        assertAll(
                () -> assertEquals(200L, dto.id()),
                () -> assertEquals(100L, dto.diarioId()),
                () -> assertEquals("SEGURANCA", dto.categoria()),
                () -> assertEquals(new MembroDiarioDto(7L, 70L, "Bruno"), dto.autor()),
                () -> assertNull(dto.paralisacao(), "sem paralisação vira null, não objeto vazio"),
                () -> assertEquals(List.of(), dto.fotos())
        );
    }

    @Test
    void mapperDiarioDistribuiFotosEntreAsOcorrencias() {
        RegistroDiario diario = diario(100L, Set.of());
        Ocorrencia comFoto = ocorrencia(200L, diario, bruno);
        Ocorrencia semFoto = ocorrencia(201L, diario, ana);
        RegistroFotografico foto = foto(300L, comFoto, "obras/2/diario/abc-laje.jpg");

        DiarioDto dto = mapper.paraDto(diario, List.of(comFoto, semFoto), List.of(foto), pessoas);

        assertAll(
                () -> assertEquals(List.of(300L), dto.ocorrencias().get(0).fotos().stream().map(f -> f.id()).toList()),
                () -> assertEquals(List.of(), dto.ocorrencias().get(1).fotos())
        );
    }

    /** A FK garante que a alocação existe; se o resumo faltar, o membro sai só com o id, sem quebrar. */
    @Test
    void membroSemResumoSaiSoComId() {
        assertEquals(new MembroDiarioDto(99L, null, null), mapper.paraMembro(99L, pessoas));
    }

    @Test
    void mapperFotoExpoeSoONomeDoArquivo() {
        RegistroFotografico foto = foto(300L, ocorrencia(200L, diario(100L, Set.of()), bruno), "obras/2/diario/abc-laje.jpg");

        assertEquals("abc-laje.jpg", mapper.paraDto(foto).nomeArquivo(), "caminho interno do storage não vaza");
    }

    @Test
    void mapperParalisacaoCopiaInicioEFim() {
        Ocorrencia ocorrencia = ocorrencia(200L, diario(100L, Set.of()), bruno);
        Paralisacao p = Paralisacao.criar(ocorrencia, HORA, HORA.plusHours(2));

        var dto = mapper.paraDto(p);

        assertAll(
                () -> assertEquals(HORA, dto.inicio()),
                () -> assertEquals(HORA.plusHours(2), dto.fim())
        );
    }

    // ---------- montagem das entidades ----------

    private RegistroDiario diario(Long id, Set<AlocacaoResumo> equipe) {
        RegistroDiario d = RegistroDiario.criar(auditavel(id), obra, LocalDate.of(2026, 11, 18),
                Clima.CHUVA_FRACA, "Concretagem", equipe.stream().map(AlocacaoResumo::alocacaoId).toList());
        ReflectionTestUtils.setField(d, "id", id);
        return d;
    }

    private Ocorrencia ocorrencia(Long id, RegistroDiario diario, AlocacaoResumo autor) {
        Ocorrencia o = Ocorrencia.criar(auditavel(id), diario, autor.alocacaoId(), HORA,
                CategoriaOcorrencia.SEGURANCA, "Sem EPI", HORA);
        ReflectionTestUtils.setField(o, "id", id);
        return o;
    }

    private RegistroFotografico foto(Long id, Ocorrencia ocorrencia, String arquivo) {
        RegistroFotografico f = RegistroFotografico.criar(auditavel(id), ocorrencia, arquivo, "Laje", HORA);
        ReflectionTestUtils.setField(f, "id", id);
        return f;
    }

    private static Auditavel auditavel(Long id) {
        Auditavel a = Auditavel.novo();
        ReflectionTestUtils.setField(a, "id", id);
        return a;
    }
}
