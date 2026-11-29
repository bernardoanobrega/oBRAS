package br.com.obras.dashboard.dto;

import java.util.List;

/** RF-13: alerta crítico com os dados consolidados da obra e os itens que o motivaram. */
public record AlertaDetalheDto(AlertaDto alerta, ObraIndicadoresDto obra, List<ItemRelacionadoDto> itens) {
}
