package br.com.obras.dashboard.dto;

import java.util.List;

/** Item que motivou o alerta: item orçado, fase, material ou equipamento. */
public record ItemRelacionadoDto(String titulo, List<ValorDto> valores) {
}
