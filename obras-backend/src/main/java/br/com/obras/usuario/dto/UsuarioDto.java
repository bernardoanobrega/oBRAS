package br.com.obras.usuario.dto;

import java.time.LocalDateTime;

public record UsuarioDto(Long id, String nome, String login, String situacao, LocalDateTime dataCadastro) {
}
