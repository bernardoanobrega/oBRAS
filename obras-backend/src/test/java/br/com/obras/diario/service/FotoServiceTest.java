package br.com.obras.diario.service;

import br.com.obras.auditoria.domain.AcaoAuditoria;
import br.com.obras.auditoria.domain.Auditavel;
import br.com.obras.auditoria.domain.RegistroAuditoria;
import br.com.obras.auditoria.service.AuditoriaService;
import br.com.obras.diario.domain.Ocorrencia;
import br.com.obras.diario.domain.RegistroDiario;
import br.com.obras.diario.domain.RegistroFotografico;
import br.com.obras.diario.mapper.DiarioMapper;
import br.com.obras.diario.repository.RegistroFotograficoRepository;
import br.com.obras.shared.exception.RegraNegocioException;
import br.com.obras.shared.storage.ArquivoStorageService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Optional;

import static br.com.obras.diario.service.DadosDiario.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FotoServiceTest {
    @Mock private RegistroFotograficoRepository fotos;
    @Mock private OcorrenciaService ocorrencias;
    @Mock private AuditoriaService auditoria;
    @Mock private ArquivoStorageService storage;
    private FotoService service;

    @BeforeEach
    void preparar() {
        autenticar();
        service = new FotoService(fotos, ocorrencias, auditoria, storage, new DiarioMapper(), CLOCK);
    }

    @AfterEach
    void limparContexto() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void anexarFotoRejeitaPdfEArquivoFalsoSemGravar() {
        Ocorrencia ocorrencia = ocorrencia(auditavel(300L), diario(auditavel(100L)), "Fachada");
        when(ocorrencias.obter(OBRA_ID, 300L)).thenReturn(ocorrencia);

        MultipartFile pdf = mock(MultipartFile.class);
        MultipartFile falso = mock(MultipartFile.class);
        when(storage.formatoReconhecido(pdf)).thenReturn(Optional.of("PDF"));
        when(storage.formatoReconhecido(falso)).thenReturn(Optional.empty());

        // D3 (L35): a regra das fotos é conferida antes do storage gravar qualquer coisa
        for (MultipartFile arquivo : List.of(pdf, falso)) {
            RegraNegocioException e = assertThrows(
                RegraNegocioException.class, () -> service.anexar(OBRA_ID, 300L, arquivo, "Fachada")
            );
            assertEquals("Fotos: use PNG ou JPG", e.getMessage());
        }
        verify(storage, never()).armazenar(any());
        verify(storage, never()).descartar(any());
        verifyNoInteractions(fotos);
    }

    @Test
    void anexarFotoRejeitaLegendaAcimaDoLimite() {
        RegraNegocioException e = assertThrows(RegraNegocioException.class,
            () -> service.anexar(OBRA_ID, 300L, mock(MultipartFile.class), "a".repeat(301)));

        assertEquals("Legenda excede 300 caracteres", e.getMessage());
        verifyNoInteractions(storage, fotos);
    }

    /** Excluir a foto marca só ela e audita a EXCLUSAO no horário do Clock (ADR-25 e ADR-26). */
    @Test
    void excluirFotoMantemOcorrenciaEAudita() {
        Auditavel diarioAuditavel = auditavel(100L);
        RegistroDiario diario = diario(diarioAuditavel);
        Auditavel ocorrenciaAuditavel = auditavel(200L);
        Ocorrencia ocorrencia = ocorrencia(ocorrenciaAuditavel, diario, "Fachada");
        Auditavel fotoAuditavel = auditavel(400L);
        RegistroFotografico foto = RegistroFotografico.criar(fotoAuditavel, ocorrencia, "2026/11/foto.jpg", null, AGORA);
        ReflectionTestUtils.setField(foto, "id", 400L);
        when(fotos.buscar(OBRA_ID, 400L)).thenReturn(Optional.of(foto));

        service.excluir(OBRA_ID, 400L);

        assertAll(
            () -> assertTrue(fotoAuditavel.isExcluido()),
            () -> assertFalse(ocorrenciaAuditavel.isExcluido()),
            () -> assertFalse(diarioAuditavel.isExcluido())
        );
        verify(auditoria).registrar(argThat((RegistroAuditoria r) ->
            r.getAcao() == AcaoAuditoria.EXCLUSAO && r.getAuditavel() == fotoAuditavel
                && USUARIO_ID.equals(r.getUsuarioId()) && AGORA.equals(r.getDataHora())));
        verify(fotos, never()).saveAndFlush(any());
    }
}
