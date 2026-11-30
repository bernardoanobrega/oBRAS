package br.com.obras.diario.domain;

import br.com.obras.auditoria.domain.AcaoAuditoria;
import br.com.obras.auditoria.domain.Auditavel;
import br.com.obras.auditoria.domain.RegistroAuditoria;
import br.com.obras.shared.exception.RegraNegocioException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class RegistroDiarioTest {
    private static final LocalDate DIA = LocalDate.of(2026, 11, 24);
    private static final LocalDateTime AGORA = DIA.atTime(17, 0);

    // ADR-21: obra e alocações são de outro módulo, então o diário guarda só os ids
    private final Long obra = 2L;
    private final Long ana = 10L;
    private final Long bruno = 11L;

    @Test
    void criaDiarioComClimaUnico() {
        RegistroDiario d = RegistroDiario.criar(
            Auditavel.novo(), obra, DIA, Clima.NUBLADO, "Concretagem da laje", List.of(ana)
        );

        assertAll(
            () -> assertEquals(DIA, d.getData()),
            () -> assertEquals(Clima.NUBLADO, d.getClima()),
            () -> assertEquals("Concretagem da laje", d.getDescricao()),
            () -> assertEquals(obra, d.getObraId()),
            () -> assertFalse(d.isExcluido()),
            () -> assertEquals(1, d.getEquipePresenteIds().size())
        );
    }

    @Test
    void rejeitaClimaNulo() {
        RegraNegocioException e = assertThrows(RegraNegocioException.class, () ->
            RegistroDiario.criar(Auditavel.novo(), obra, DIA, null, null, List.of())
        );
        assertEquals("Clima do diário é obrigatório", e.getMessage());
    }

    @Test
    void rejeitaDataNula() {
        RegraNegocioException e = assertThrows(RegraNegocioException.class, () ->
            RegistroDiario.criar(Auditavel.novo(), obra, null, Clima.ENSOLARADO, null, List.of())
        );
        assertEquals("Data do diário é obrigatória", e.getMessage());
    }

    @Test
    void atualizaDescricaoEClimaSemAlterarData() {
        RegistroDiario d = RegistroDiario.criar(
            Auditavel.novo(), obra, DIA, Clima.ENSOLARADO, "Manhã seca", List.of(ana)
        );

        d.editar(Clima.CHUVA_FORTE, "Chuva à tarde", List.of(bruno), 1L, AGORA);

        assertAll(
            () -> assertEquals(Clima.CHUVA_FORTE, d.getClima()),
            () -> assertEquals("Chuva à tarde", d.getDescricao()),
            () -> assertEquals(DIA, d.getData()),
            () -> assertTrue(d.getEquipePresenteIds().contains(bruno)),
            () -> assertFalse(d.getEquipePresenteIds().contains(ana))
        );
    }

    @Test
    void editarRejeitaClimaNuloEMantemEstado() {
        RegistroDiario d = RegistroDiario.criar(
            Auditavel.novo(), obra, DIA, Clima.ENSOLARADO, "Manhã seca", List.of(ana)
        );

        assertThrows(RegraNegocioException.class, () -> d.editar(null, "Outra", List.of(), 1L, AGORA));

        assertAll(
            () -> assertEquals(Clima.ENSOLARADO, d.getClima()),
            () -> assertEquals("Manhã seca", d.getDescricao()),
            () -> assertTrue(d.getEquipePresenteIds().contains(ana))
        );
    }

    @Test
    void equipePresenteNaoAceitaDuplicata() {
        // a mesma alocação informada duas vezes conta uma vez (Set de ids)
        RegistroDiario d = RegistroDiario.criar(
            Auditavel.novo(), obra, DIA, Clima.NUBLADO, null, List.of(30L, 30L)
        );

        assertEquals(1, d.getEquipePresenteIds().size());
    }

    @Test
    void exclusaoLogicaMarcaExcluidoSemApagarDados() {
        RegistroDiario d = RegistroDiario.criar(
            Auditavel.novo(), obra, DIA, Clima.NUBLADO, "Dia normal", List.of(ana)
        );

        RegistroAuditoria r = d.excluir(55L, AGORA);

        assertAll(
            () -> assertTrue(d.isExcluido()),
            () -> assertTrue(d.getAuditavel().isExcluido()),
            () -> assertEquals(AcaoAuditoria.EXCLUSAO, r.getAcao()),
            () -> assertEquals(AGORA, r.getDataHora()),
            () -> assertEquals(Clima.NUBLADO, d.getClima()),
            () -> assertEquals(DIA, d.getData())
        );
    }

    @Test
    void editarGeraAuditoriaSoComOsCamposQueMudaram() {
        RegistroDiario d = RegistroDiario.criar(
            Auditavel.novo(), obra, DIA, Clima.ENSOLARADO, "Manhã seca", List.of(ana)
        );

        RegistroAuditoria r = d.editar(Clima.CHUVA_FORTE, "Manhã seca", List.of(ana, bruno), 55L, AGORA);

        assertAll(
            () -> assertEquals(AcaoAuditoria.EDICAO, r.getAcao()),
            () -> assertEquals(55L, r.getUsuarioId()),
            () -> assertEquals(AGORA, r.getDataHora()),
            () -> assertEquals("{\"campos\":[\"clima\",\"equipePresente\"]}", r.getDetalhe())
        );
    }
}
