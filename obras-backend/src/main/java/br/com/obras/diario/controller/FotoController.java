package br.com.obras.diario.controller;

import br.com.obras.diario.dto.FotoDto;
import br.com.obras.diario.service.FotoService;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.parameters.P;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/obras/{obraId}")
public class FotoController {
    private final FotoService service;

    public FotoController(FotoService service) {
        this.service = service;
    }

    @PostMapping(
        value = "/ocorrencias/{ocorrenciaId}/fotos",
        consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@perm.pode(#obraId, 'DETALHES_OBRA', 'CRIAR')")
    public FotoDto anexarFoto(
        @PathVariable @P("obraId") Long obraId,
        @PathVariable Long ocorrenciaId,
        @RequestPart("arquivo") MultipartFile arquivo,
        @RequestPart(value = "legenda", required = false) String legenda
    ) {
        return service.anexar(obraId, ocorrenciaId, arquivo, legenda);
    }

    @GetMapping("/fotos/{fotoId}")
    @PreAuthorize("@perm.pode(#obraId, 'DETALHES_OBRA', 'VISUALIZAR')")
    public ResponseEntity<Resource> buscarFoto(
        @PathVariable @P("obraId") Long obraId,
        @PathVariable Long fotoId
    ) {
        var download = service.buscar(obraId, fotoId);
        return ResponseEntity.ok()
            .contentType(download.mediaType())
            .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + download.nomeArquivo() + "\"")
            .body(download.resource());
    }

    @DeleteMapping("/fotos/{fotoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("@perm.pode(#obraId, 'DETALHES_OBRA', 'EXCLUIR')")
    public void excluirFoto(
        @PathVariable @P("obraId") Long obraId,
        @PathVariable Long fotoId
    ) {
        service.excluir(obraId, fotoId);
    }
}
