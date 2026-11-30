package br.com.obras.diario.service;

import br.com.obras.auditoria.domain.Auditavel;
import br.com.obras.diario.domain.CategoriaOcorrencia;
import br.com.obras.diario.domain.Clima;
import br.com.obras.diario.domain.Ocorrencia;
import br.com.obras.diario.domain.RegistroDiario;
import br.com.obras.shared.port.AlocacaoResumo;
import br.com.obras.shared.security.UsuarioAutenticado;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;

/** Dados e relógio comuns aos testes unitários dos services do diário. */
final class DadosDiario {
    static final Long OBRA_ID = 2L;
    static final Long USUARIO_ID = 10L;
    static final LocalDate DATA = LocalDate.of(2026, 11, 18);
    static final LocalDateTime AGORA = DATA.atTime(17, 0);
    /** Relógio fixo (ADR-26): "agora" é sempre 18/11/2026 17:00 em São Paulo. */
    static final Clock CLOCK = Clock.fixed(
        AGORA.atZone(ZoneId.of("America/Sao_Paulo")).toInstant(), ZoneId.of("America/Sao_Paulo"));

    private DadosDiario() {}

    static void autenticar() {
        var auth = new UsernamePasswordAuthenticationToken(
            new UsuarioAutenticado(USUARIO_ID, "admin"), null, List.of()
        );
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    static Auditavel auditavel(Long id) {
        Auditavel auditavel = Auditavel.novo();
        ReflectionTestUtils.setField(auditavel, "id", id);
        return auditavel;
    }

    static AlocacaoResumo alocacao(Long id) {
        return new AlocacaoResumo(id, USUARIO_ID, "Maria");
    }

    /** O diário guarda só o id da obra (ADR-21). */
    static RegistroDiario diario(Auditavel auditavel) {
        RegistroDiario diario = RegistroDiario.criar(
            auditavel, OBRA_ID, DATA, Clima.NUBLADO, "Registro", Set.of()
        );
        ReflectionTestUtils.setField(diario, "id", auditavel.getId());
        return diario;
    }

    static Ocorrencia ocorrencia(Auditavel auditavel, RegistroDiario diario, String descricao) {
        Ocorrencia ocorrencia = Ocorrencia.criar(
            auditavel, diario, 7L, DATA.atTime(9, 0), CategoriaOcorrencia.OUTRO, descricao, AGORA
        );
        ReflectionTestUtils.setField(ocorrencia, "id", auditavel.getId());
        return ocorrencia;
    }
}
