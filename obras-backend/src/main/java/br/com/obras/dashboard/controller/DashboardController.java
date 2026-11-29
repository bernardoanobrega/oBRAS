package br.com.obras.dashboard.controller;

import br.com.obras.dashboard.domain.TipoAlerta;
import br.com.obras.dashboard.dto.AlertaDetalheDto;
import br.com.obras.dashboard.dto.DashboardDto;
import br.com.obras.dashboard.service.DashboardService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** UC03: dashboard multi-obras. Exige DASHBOARD:VISUALIZAR global (perfil de escritório). */
@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {
    private final DashboardService service;

    public DashboardController(DashboardService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("@perm.podeGlobal('DASHBOARD', 'VISUALIZAR')")
    public DashboardDto consolidar() {
        return service.consolidar();
    }

    @GetMapping("/obras/{obraId}/alertas/{tipo}")
    @PreAuthorize("@perm.podeGlobal('DASHBOARD', 'VISUALIZAR')")
    public AlertaDetalheDto detalharAlerta(@PathVariable Long obraId, @PathVariable TipoAlerta tipo) {
        return service.detalharAlerta(obraId, tipo);
    }
}
