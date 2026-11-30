package br.com.obras.diario.domain;

import br.com.obras.auditoria.domain.AcaoAuditoria;
import br.com.obras.auditoria.domain.Auditavel;
import br.com.obras.auditoria.domain.RegistroAuditoria;
import br.com.obras.shared.exception.RegraNegocioException;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class RegistroFotograficoTest {
    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 11, 24, 9, 30);
    private final Ocorrencia ocorrencia = mock(Ocorrencia.class);

    @Test
    void criaFotoVinculadaAOcorrencia() {
        RegistroFotografico f = RegistroFotografico.criar(
            Auditavel.novo(), ocorrencia, "2026/11/fachada.jpg", "Fachada leste", AGORA
        );

        assertAll(
            () -> assertSame(ocorrencia, f.getOcorrencia()),
            () -> assertEquals("2026/11/fachada.jpg", f.getArquivo()),
            () -> assertEquals("Fachada leste", f.getLegenda()),
            () -> assertEquals(AGORA, f.getDataEnvio())
        );
    }

    @Test
    void rejeitaFotoSemOcorrencia() {
        RegraNegocioException e = assertThrows(RegraNegocioException.class, () ->
            RegistroFotografico.criar(Auditavel.novo(), null, "2026/11/avulsa.jpg", null, AGORA)
        );
        assertEquals("Foto precisa estar vinculada a uma ocorrência", e.getMessage());
    }

    @Test
    void rejeitaFotoSemArquivo() {
        assertThrows(RegraNegocioException.class, () ->
            RegistroFotografico.criar(Auditavel.novo(), ocorrencia, " ", "Sem arquivo", AGORA)
        );
    }

    @Test
    void excluirMarcaAuditavelEGeraRegistroDeExclusao() {
        RegistroFotografico f = RegistroFotografico.criar(
            Auditavel.novo(), ocorrencia, "2026/11/fachada.jpg", null, AGORA
        );

        RegistroAuditoria r = f.excluir(55L, AGORA);

        assertAll(
            () -> assertTrue(f.getAuditavel().isExcluido()),
            () -> assertEquals(AcaoAuditoria.EXCLUSAO, r.getAcao()),
            () -> assertEquals(55L, r.getUsuarioId())
        );
    }
}
