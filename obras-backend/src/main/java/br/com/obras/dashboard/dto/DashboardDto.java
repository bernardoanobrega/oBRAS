package br.com.obras.dashboard.dto;

import java.util.List;

/** Dashboard multi-obras (RF-12): resumo da carteira, indicadores por obra e alertas (críticos primeiro). */
public record DashboardDto(ResumoDashboardDto resumo, List<ObraIndicadoresDto> obras, List<AlertaDto> alertas) {
}
