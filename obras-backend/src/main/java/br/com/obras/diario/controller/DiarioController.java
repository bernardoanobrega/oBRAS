package br.com.obras.diario.controller;

import br.com.obras.diario.dto.AlterarDiarioDto;
import br.com.obras.diario.dto.DiarioDto;
import br.com.obras.diario.dto.DiarioResumoDto;
import br.com.obras.diario.dto.NovoDiarioDto;
import br.com.obras.diario.service.DiarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.parameters.P;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/obras/{obraId}")
public class DiarioController {
    private final DiarioService service;

    public DiarioController(DiarioService service) {
        this.service = service;
    }

    @GetMapping("/diarios")
    @PreAuthorize("@perm.pode(#obraId, 'DETALHES_OBRA', 'VISUALIZAR')")
    public List<DiarioResumoDto> listar(@PathVariable @P("obraId") Long obraId) {
        return service.listar(obraId);
    }

    @PostMapping("/diarios")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@perm.pode(#obraId, 'DETALHES_OBRA', 'CRIAR')")
    public DiarioDto criar(
        @PathVariable @P("obraId") Long obraId,
        @Valid @RequestBody NovoDiarioDto dto
    ) {
        return service.criar(obraId, dto);
    }

    @GetMapping("/diarios/{diarioId}")
    @PreAuthorize("@perm.pode(#obraId, 'DETALHES_OBRA', 'VISUALIZAR')")
    public DiarioDto buscar(
        @PathVariable @P("obraId") Long obraId,
        @PathVariable Long diarioId
    ) {
        return service.buscar(obraId, diarioId);
    }

    @PutMapping("/diarios/{diarioId}")
    @PreAuthorize("@perm.pode(#obraId, 'DETALHES_OBRA', 'EDITAR')")
    public DiarioDto editar(
        @PathVariable @P("obraId") Long obraId,
        @PathVariable Long diarioId,
        @Valid @RequestBody AlterarDiarioDto dto
    ) {
        return service.editar(obraId, diarioId, dto);
    }

    @DeleteMapping("/diarios/{diarioId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("@perm.pode(#obraId, 'DETALHES_OBRA', 'EXCLUIR')")
    public void excluir(
        @PathVariable @P("obraId") Long obraId,
        @PathVariable Long diarioId
    ) {
        service.excluir(obraId, diarioId);
    }
}
