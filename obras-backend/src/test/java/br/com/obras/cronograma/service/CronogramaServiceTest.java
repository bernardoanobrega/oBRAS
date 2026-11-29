package br.com.obras.cronograma.service;

import br.com.obras.cronograma.domain.Cronograma;
import br.com.obras.cronograma.dto.CronogramaDto;
import br.com.obras.cronograma.repository.CronogramaRepository;
import br.com.obras.shared.security.AutorizacaoPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CronogramaServiceTest {
    private static final Long OBRA_ID = 3L;

    private CronogramaRepository cronogramas;
    private CronogramaService service;

    @BeforeEach
    void configurar() {
        cronogramas = mock(CronogramaRepository.class);
        service = new CronogramaService(cronogramas, mock(AutorizacaoPort.class));
    }

    @Test
    void buscaCronogramaOpcionalDaObraQuandoExiste() {
        when(cronogramas.findByObraId(OBRA_ID)).thenReturn(Optional.of(Cronograma.criar(OBRA_ID)));

        Optional<CronogramaDto> cronograma = service.buscarPorObraOpcional(OBRA_ID);

        assertEquals(OBRA_ID, cronograma.orElseThrow().obraId());
    }

    @Test
    void devolveVazioQuandoObraNaoTemCronograma() {
        when(cronogramas.findByObraId(OBRA_ID)).thenReturn(Optional.empty());

        assertTrue(service.buscarPorObraOpcional(OBRA_ID).isEmpty());
    }
}
