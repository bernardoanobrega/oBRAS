package br.com.obras.usuario.mapper;

import br.com.obras.usuario.domain.Usuario;
import br.com.obras.usuario.dto.UsuarioDto;
import org.springframework.stereotype.Component;

@Component
public class UsuarioMapper {

    public UsuarioDto paraDto(Usuario u) {
        return new UsuarioDto(
            u.getId(),
            u.getNome(),
            u.getCredencial().getLogin(),
            u.getSituacao().name(),
            u.getDataCadastro()
        );
    }
}
