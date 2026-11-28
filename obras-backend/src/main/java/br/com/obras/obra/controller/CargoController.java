package br.com.obras.obra.controller;

import br.com.obras.obra.dto.CargoDto;
import br.com.obras.shared.port.CargoConsultaPort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/cargos")
public class CargoController {
    private final CargoConsultaPort cargos;

    public CargoController(CargoConsultaPort cargos) {
        this.cargos = cargos;
    }

    /**
     * Ler a lista de cargos também é preciso para ALOCAR (CRIAR), não só para alterar cargos (EDITAR).
     * As ações continuam independentes: CRIAR não dá EDITAR (confirmação de 2026-11-28 no README de ADRs).
     */
    @GetMapping
    @PreAuthorize("@perm.podeGlobal('DETALHES_OBRA', 'CRIAR') or " +
                  "@perm.podeEmAlgumaObra('DETALHES_OBRA', 'CRIAR') or " +
                  "@perm.podeGlobal('DETALHES_OBRA', 'EDITAR') or " +
                  "@perm.podeEmAlgumaObra('DETALHES_OBRA', 'EDITAR')")
    public List<CargoDto> listar() {
        return cargos.listar().stream().map(CargoDto::de).toList();
    }

    @PostMapping
    @PreAuthorize("@perm.podeGlobal('DETALHES_OBRA', 'EDITAR') or " +
                  "@perm.podeEmAlgumaObra('DETALHES_OBRA', 'EDITAR')")
    public void criar() {
    }

    @PutMapping("/{id}")
    @PreAuthorize("@perm.podeGlobal('DETALHES_OBRA', 'EDITAR') or " +
                  "@perm.podeEmAlgumaObra('DETALHES_OBRA', 'EDITAR')")
    public void atualizar(@PathVariable Long id) {
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@perm.podeGlobal('DETALHES_OBRA', 'EDITAR') or " +
                  "@perm.podeEmAlgumaObra('DETALHES_OBRA', 'EDITAR')")
    public void excluir(@PathVariable Long id) {
    }
}
