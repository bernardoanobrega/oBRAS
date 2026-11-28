package br.com.obras.usuario.mapper;

import br.com.obras.usuario.domain.Usuario;
import br.com.obras.usuario.dto.UsuarioDto;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.lang.reflect.RecordComponent;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UsuarioMapperTest {
    private static final LocalDateTime CADASTRO = LocalDateTime.of(2026, 11, 18, 10, 0);
    private final UsuarioMapper mapper = new UsuarioMapper();

    @Test
    void mapperExpoeLoginESituacaoSemSenha() {
        Usuario usuario = Usuario.cadastrar("Ana", "ana", "hash-secreto");
        ReflectionTestUtils.setField(usuario, "id", 10L);
        ReflectionTestUtils.setField(usuario, "dataCadastro", CADASTRO);

        UsuarioDto dto = mapper.paraDto(usuario);

        assertAll(
            () -> assertEquals(10L, dto.id()),
            () -> assertEquals("Ana", dto.nome()),
            () -> assertEquals("ana", dto.login()),
            () -> assertEquals("ATIVO", dto.situacao()),
            () -> assertEquals(CADASTRO, dto.dataCadastro())
        );
    }

    @Test
    void dtoContinuaComMesmosComponentesDoJson() {
        assertAll(
            () -> assertEquals(
                List.of("id", "nome", "login", "situacao", "dataCadastro"),
                Arrays.stream(UsuarioDto.class.getRecordComponents()).map(RecordComponent::getName).toList()),
            () -> assertTrue(Arrays.stream(UsuarioDto.class.getRecordComponents())
                .map(RecordComponent::getName).noneMatch("senhaHash"::equals))
        );
    }
}
