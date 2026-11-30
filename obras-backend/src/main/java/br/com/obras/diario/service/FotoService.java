package br.com.obras.diario.service;

import br.com.obras.auditoria.domain.AcaoAuditoria;
import br.com.obras.auditoria.domain.Auditavel;
import br.com.obras.auditoria.service.AuditoriaService;
import br.com.obras.diario.domain.Ocorrencia;
import br.com.obras.diario.domain.RegistroFotografico;
import br.com.obras.diario.dto.FotoDownloadDto;
import br.com.obras.diario.dto.FotoDto;
import br.com.obras.diario.mapper.DiarioMapper;
import br.com.obras.diario.repository.RegistroFotograficoRepository;
import br.com.obras.shared.exception.RecursoNaoEncontradoException;
import br.com.obras.shared.exception.RegraNegocioException;
import br.com.obras.shared.security.CurrentUser;
import br.com.obras.shared.storage.ArquivoArmazenado;
import br.com.obras.shared.storage.ArquivoStorageService;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Set;

/** Regras das fotos das ocorrências (registro fotográfico, ADR-02). */
@Service
@Transactional
public class FotoService {
    private static final Set<String> FORMATOS_FOTO = Set.of("PNG", "JPG");
    private static final String MSG_FORMATO_FOTO = "Fotos: use PNG ou JPG";
    /** Mesmo limite da coluna {@code registro_fotografico.legenda} (V4). */
    private static final int LEGENDA_MAXIMA = 300;

    private final RegistroFotograficoRepository fotos;
    private final OcorrenciaService ocorrencias;
    private final AuditoriaService auditoria;
    private final ArquivoStorageService storage;
    private final DiarioMapper mapper;
    private final Clock clock;

    public FotoService(
        RegistroFotograficoRepository fotos,
        OcorrenciaService ocorrencias,
        AuditoriaService auditoria,
        ArquivoStorageService storage,
        DiarioMapper mapper,
        Clock clock
    ) {
        this.fotos = fotos;
        this.ocorrencias = ocorrencias;
        this.auditoria = auditoria;
        this.storage = storage;
        this.mapper = mapper;
        this.clock = clock;
    }

    public FotoDto anexar(Long obraId, Long ocorrenciaId, MultipartFile arquivo, String legenda) {
        if (legenda != null && legenda.length() > LEGENDA_MAXIMA) {
            throw new RegraNegocioException("Legenda excede " + LEGENDA_MAXIMA + " caracteres");
        }
        Ocorrencia ocorrencia = ocorrencias.obter(obraId, ocorrenciaId);
        exigirFormatoDeFoto(arquivo);
        ArquivoArmazenado armazenado = storage.armazenar(arquivo);
        descartarSeTransacaoForDesfeita(armazenado.localizador());
        Auditavel auditavel = auditoria.criar(AcaoAuditoria.CRIACAO, null);
        RegistroFotografico foto = RegistroFotografico.criar(
            auditavel, ocorrencia, armazenado.localizador(), legenda, LocalDateTime.now(clock)
        );
        return mapper.paraDto(fotos.saveAndFlush(foto));
    }

    @Transactional(readOnly = true)
    public FotoDownloadDto buscar(Long obraId, Long fotoId) {
        RegistroFotografico foto = obter(obraId, fotoId);
        Resource resource = storage.carregar(foto.getArquivo());
        return mapper.paraDownload(foto, resource);
    }

    public void excluir(Long obraId, Long fotoId) {
        auditoria.registrar(obter(obraId, fotoId).excluir(CurrentUser.id(), LocalDateTime.now(clock)));
    }

    /**
     * O disco não participa da transação do banco: se ela for desfeita, o arquivo já
     * gravado ficaria órfão. O gancho {@code afterCompletion} roda quando a transação
     * termina, inclusive se a falha for no commit, depois que este método já retornou,
     * e apaga o arquivo se o resultado foi rollback. Mesmo padrão do DocumentoService.
     */
    private void descartarSeTransacaoForDesfeita(String localizador) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) storage.descartar(localizador);
            }
        });
    }

    /**
     * Fotos aceitam só PNG/JPG (RNF-10), pela assinatura real. Confere antes de gravar:
     * nada vai ao disco, e qualquer formato inválido (PDF, arquivo falso) recebe a
     * mensagem das fotos, não a do storage compartilhado, que é a dos documentos.
     * Arquivo ausente ou vazio segue para o storage, que responde "Arquivo não informado".
     */
    private void exigirFormatoDeFoto(MultipartFile arquivo) {
        if (arquivo == null || arquivo.isEmpty()) return;
        boolean ehFoto = storage.formatoReconhecido(arquivo).filter(FORMATOS_FOTO::contains).isPresent();
        if (!ehFoto) throw new RegraNegocioException(MSG_FORMATO_FOTO);
    }

    private RegistroFotografico obter(Long obraId, Long fotoId) {
        return fotos.buscar(obraId, fotoId)
            .orElseThrow(() -> new RecursoNaoEncontradoException("RegistroFotografico", fotoId));
    }
}
