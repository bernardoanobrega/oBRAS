package br.com.obras.obra.dto;

import java.time.LocalDate;
import java.util.List;

public record EquipeMembroDto(
    Long usuarioId,
    String nome,
    List<String> cargos,
    LocalDate dataInicio
) {
}