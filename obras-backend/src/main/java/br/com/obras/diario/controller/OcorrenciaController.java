package br.com.obras.diario.controller;

import br.com.obras.diario.dto.AlterarOcorrenciaDto;
import br.com.obras.diario.dto.NovaOcorrenciaDto;
import br.com.obras.diario.dto.NovaOcorrenciaRapidaDto;
import br.com.obras.diario.dto.OcorrenciaDto;
import br.com.obras.diario.service.OcorrenciaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.parameters.P;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/obras/{obraId}")
public class OcorrenciaController {
    private final OcorrenciaService service;

    public OcorrenciaController(OcorrenciaService service) {
        this.service = service;
    }

    @PostMapping("/diarios/{diarioId}/ocorrencias")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@perm.pode(#obraId, 'DETALHES_OBRA', 'CRIAR')")
    public OcorrenciaDto adicionarOcorrencia(
        @PathVariable @P("obraId") Long obraId,
        @PathVariable Long diarioId,
        @Valid @RequestBody NovaOcorrenciaDto dto
    ) {
        return service.adicionar(obraId, diarioId, dto);
    }

    @PutMapping("/ocorrencias/{ocorrenciaId}")
    @PreAuthorize("@perm.pode(#obraId, 'DETALHES_OBRA', 'EDITAR')")
    public OcorrenciaDto editarOcorrencia(
        @PathVariable @P("obraId") Long obraId,
        @PathVariable Long ocorrenciaId,
        @Valid @RequestBody AlterarOcorrenciaDto dto
    ) {
        return service.editar(obraId, ocorrenciaId, dto);
    }

    @DeleteMapping("/ocorrencias/{ocorrenciaId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("@perm.pode(#obraId, 'DETALHES_OBRA', 'EXCLUIR')")
    public void excluirOcorrencia(
        @PathVariable @P("obraId") Long obraId,
        @PathVariable Long ocorrenciaId
    ) {
        service.excluir(obraId, ocorrenciaId);
    }

    @PostMapping("/ocorrencias-rapidas")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@perm.pode(#obraId, 'DETALHES_OBRA', 'CRIAR')")
    public OcorrenciaDto ocorrenciaRapida(
        @PathVariable @P("obraId") Long obraId,
        @Valid @RequestBody NovaOcorrenciaRapidaDto dto
    ) {
        return service.registrarRapida(obraId, dto);
    }
}
