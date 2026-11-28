package br.com.obras.shared.port;

/** Alocação de um usuário numa obra, vista de fora do módulo obra (ADR-22). */
public record AlocacaoResumo(Long alocacaoId, Long usuarioId, String nome) {}
