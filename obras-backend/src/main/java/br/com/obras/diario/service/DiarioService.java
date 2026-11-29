package br.com.obras.diario.service;

import jakarta.persistence.LockModeType;
import jakarta.persistence.EntityManager;
import br.com.obras.auditoria.domain.AcaoAuditoria;
import br.com.obras.auditoria.domain.Auditavel;
import br.com.obras.auditoria.service.AuditoriaService;
import br.com.obras.diario.domain.CategoriaOcorrencia;
import br.com.obras.diario.domain.Clima;
import br.com.obras.diario.domain.Ocorrencia;
import br.com.obras.diario.domain.Paralisacao;
import br.com.obras.diario.domain.RegistroDiario;
import br.com.obras.diario.domain.RegistroFotografico;
import br.com.obras.diario.dto.AlterarDiarioDto;
import br.com.obras.diario.dto.AlterarOcorrenciaDto;
import br.com.obras.diario.dto.DiarioDto;
import br.com.obras.diario.dto.DiarioResumoDto;
import br.com.obras.diario.dto.FotoDownloadDto;
import br.com.obras.diario.dto.FotoDto;
import br.com.obras.diario.dto.NovaOcorrenciaDto;
import br.com.obras.diario.dto.NovaOcorrenciaRapidaDto;
import br.com.obras.diario.dto.NovoDiarioDto;
import br.com.obras.diario.dto.OcorrenciaDto;
import br.com.obras.diario.dto.ParalisacaoDto;
import br.com.obras.diario.mapper.DiarioMapper;
import br.com.obras.diario.repository.ContagemOcorrencias;
import br.com.obras.diario.repository.OcorrenciaRepository;
import br.com.obras.diario.repository.ParalisacaoRepository;
import br.com.obras.diario.repository.RegistroDiarioRepository;
import br.com.obras.diario.repository.RegistroFotograficoRepository;
import br.com.obras.shared.exception.RecursoNaoEncontradoException;
import br.com.obras.shared.exception.RegraNegocioException;
import br.com.obras.shared.port.AlocacaoResumo;
import br.com.obras.shared.port.ObraEquipePort;
import br.com.obras.shared.security.CurrentUser;
import br.com.obras.shared.storage.ArquivoArmazenado;
import br.com.obras.shared.storage.ArquivoStorageService;
import org.springframework.core.io.Resource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional
public class DiarioService {
    private static final Set<String> FORMATOS_FOTO = Set.of("PNG", "JPG");
    private static final String MSG_DUPLICADO = "Já existe registro para o dia";
    private static final String MSG_FORMATO_FOTO = "Fotos: use PNG ou JPG";

    private final RegistroDiarioRepository diarios;
    private final OcorrenciaRepository ocorrencias;
    private final ParalisacaoRepository paralisacoes;
    private final RegistroFotograficoRepository fotos;
    /** Obra e equipe vêm do módulo obra por port, sem importá-lo (ADR-21/22). */
    private final ObraEquipePort obras;
    private final AuditoriaService auditoria;
    private final ArquivoStorageService storage;
    private final DiarioMapper mapper;
    private final EntityManager em;
    private final TransactionTemplate transacao;

    public DiarioService(
        RegistroDiarioRepository diarios,
        OcorrenciaRepository ocorrencias,
        ParalisacaoRepository paralisacoes,
        RegistroFotograficoRepository fotos,
        ObraEquipePort obras,
        AuditoriaService auditoria,
        ArquivoStorageService storage,
        DiarioMapper mapper,
        EntityManager em,
        PlatformTransactionManager transacoes
    ) {
        this.transacao = new TransactionTemplate(transacoes);
        this.mapper = mapper;
        this.em = em;
        this.diarios = diarios;
        this.ocorrencias = ocorrencias;
        this.paralisacoes = paralisacoes;
        this.fotos = fotos;
        this.obras = obras;
        this.auditoria = auditoria;
        this.storage = storage;
    }

    @Transactional(readOnly = true)
    public List<DiarioResumoDto> listar(Long obraId) {
        obras.exigirObra(obraId);
        List<RegistroDiario> lista = diarios.listarPorObra(obraId);
        if (lista.isEmpty()) return List.of();

        // Uma consulta para todas as contagens, em vez de uma por diário (N+1).
        Map<Long, Long> totais = ocorrencias.contarPorDiarios(
                lista.stream().map(RegistroDiario::getId).toList()
            ).stream()
            .collect(Collectors.toMap(ContagemOcorrencias::diarioId, ContagemOcorrencias::total));

        return lista.stream()
            .map(d -> mapper.paraResumo(d, totais.getOrDefault(d.getId(), 0L)))
            .toList();
    }

    public DiarioDto criar(Long obraId, NovoDiarioDto dto) {
        RegistroDiario diario = criarDiario(
            obraId, dto.data(), dto.clima(), dto.descricao(), dto.equipePresenteIds()
        );
        return mapper.paraDto(diario, List.of(), List.of(), pessoasDe(diario, List.of()));
    }

    @Transactional(readOnly = true)
    public DiarioDto buscar(Long obraId, Long diarioId) {
        RegistroDiario diario = diarios.buscarComEquipe(obraId, diarioId)
            .orElseThrow(() -> new RecursoNaoEncontradoException("RegistroDiario", diarioId));
        return montarDiario(diario);
    }

    public DiarioDto editar(Long obraId, Long diarioId, AlterarDiarioDto dto) {
        RegistroDiario diario = obterDiario(obraId, diarioId);
        exigirVersaoAtual(diario.getVersao(), dto.versao());
        diario.editar(dto.clima(), dto.descricao(), validarEquipe(obraId, dto.equipePresenteIds()));
        auditoria.registrar(diario.getAuditavel(), AcaoAuditoria.EDICAO, null);
        return montarDiario(diarios.saveAndFlush(diario));
    }

    /**
     * Exclusão lógica em cascata (L36): o diário, as ocorrências ativas dele e as
     * fotos dessas ocorrências são marcados como excluídos, cada um com o próprio
     * registro de auditoria EXCLUSAO, na mesma transação. Nada é apagado do banco.
     */
    public void excluir(Long obraId, Long diarioId) {
        RegistroDiario diario = obterDiario(obraId, diarioId);
        // fotos primeiro: a consulta só enxerga fotos de ocorrências ainda ativas
        fotos.listarPorDiario(diarioId).forEach(f -> auditoria.excluir(f.getAuditavel()));
        ocorrencias.listarPorDiario(diarioId).forEach(o -> auditoria.excluir(o.getAuditavel()));
        auditoria.excluir(diario.getAuditavel());
        diario.excluirLogico();
        diarios.saveAndFlush(diario);
    }

    public OcorrenciaDto adicionarOcorrencia(Long obraId, Long diarioId, NovaOcorrenciaDto dto) {
        RegistroDiario diario = obterDiario(obraId, diarioId);
        return criarOcorrencia(
            diario, dto.categoria(), dto.descricao(), dto.dataHora(), dto.paralisacao()
        );
    }

    public OcorrenciaDto editarOcorrencia(Long obraId, Long ocorrenciaId, AlterarOcorrenciaDto dto) {
        Ocorrencia ocorrencia = obterOcorrencia(obraId, ocorrenciaId);
        exigirVersaoAtual(ocorrencia.getVersao(), dto.versao());
        ocorrencia.editar(dto.dataHora(), dto.categoria(), dto.descricao());

        Paralisacao atual = ocorrencia.getParalisacao();
        if (dto.paralisacao() == null) {
            if (atual != null) {
                paralisacoes.delete(atual);
                ocorrencia.definirParalisacao(null);
            }
        } else if (atual == null) {
            Paralisacao criada = paralisacoes.saveAndFlush(Paralisacao.criar(
                ocorrencia, dto.paralisacao().inicio(), dto.paralisacao().fim()
            ));
            ocorrencia.definirParalisacao(criada);
        } else {
            atual.editar(dto.paralisacao().inicio(), dto.paralisacao().fim());
        }

        auditoria.registrar(ocorrencia.getAuditavel(), AcaoAuditoria.EDICAO, null);
        Ocorrencia salva = ocorrencias.saveAndFlush(ocorrencia);
        // D3 (ADR-23): toda edição muda a versão, até a que só mexe na paralisação (outra tabela).
        // PESSIMISTIC_FORCE_INCREMENT aumenta na hora (o OPTIMISTIC só no commit, depois de a
        // resposta sair com a versão velha) e trava a linha até o fim da transação.
        em.lock(salva, LockModeType.PESSIMISTIC_FORCE_INCREMENT);
        return mapper.paraDto(salva, fotos.listarPorOcorrencia(salva.getId()),
            obras.resumos(List.of(salva.getAlocacaoObraId())));
    }

    /** Exclusão lógica da ocorrência e das fotos dela, cada uma auditada (L36). */
    public void excluirOcorrencia(Long obraId, Long ocorrenciaId) {
        Ocorrencia ocorrencia = obterOcorrencia(obraId, ocorrenciaId);
        fotos.listarPorOcorrencia(ocorrenciaId).forEach(f -> auditoria.excluir(f.getAuditavel()));
        auditoria.excluir(ocorrencia.getAuditavel());
    }

    /**
     * Ocorrência rápida (L33): usa o diário ativo do dia ou cria um (clima obrigatório),
     * tudo numa única transação.
     *
     * <p>Condição de corrida (ADR-19): se outra requisição criar o diário do mesmo dia
     * ao mesmo tempo, o índice único barra o nosso INSERT e o PostgreSQL invalida a
     * transação. Por isso a transação é aberta aqui, pelo {@link TransactionTemplate}, e
     * não pelo {@code @Transactional}: descartamos a que falhou e repetimos uma vez numa
     * transação nova, que já enxerga o diário confirmado pela outra e se vincula a ele.
     */
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public OcorrenciaDto ocorrenciaRapida(Long obraId, NovaOcorrenciaRapidaDto dto) {
        try {
            return transacao.execute(status -> tentarOcorrenciaRapida(obraId, dto));
        } catch (DiarioDuplicadoException corrida) {
            return transacao.execute(status -> tentarOcorrenciaRapida(obraId, dto));
        }
    }

    private OcorrenciaDto tentarOcorrenciaRapida(Long obraId, NovaOcorrenciaRapidaDto dto) {
        obras.exigirObra(obraId);
        RegistroDiario diario = diarios.buscarAtivoPorData(obraId, dto.data()).orElse(null);
        if (diario == null) {
            if (dto.clima() == null) {
                throw new RegraNegocioException("Clima é obrigatório quando não existe diário no dia");
            }
            // D4: o diário nasce sem descrição; a descrição do dia não é o texto da ocorrência
            diario = criarDiario(obraId, dto.data(), dto.clima(), null, Set.of());
        }
        CategoriaOcorrencia categoria = dto.categoria() == null
            ? CategoriaOcorrencia.OUTRO
            : dto.categoria();
        return criarOcorrencia(diario, categoria, dto.descricao(), dto.dataHora(), null);
    }

    public FotoDto anexarFoto(Long obraId, Long ocorrenciaId, MultipartFile arquivo, String legenda) {
        if (legenda != null && legenda.length() > 300) {
            throw new RegraNegocioException("Legenda excede 300 caracteres");
        }
        Ocorrencia ocorrencia = obterOcorrencia(obraId, ocorrenciaId);
        exigirFormatoDeFoto(arquivo);
        ArquivoArmazenado armazenado = storage.armazenar(arquivo);
        descartarSeTransacaoForDesfeita(armazenado.localizador());
        Auditavel auditavel = auditoria.criar(AcaoAuditoria.CRIACAO, null);
        RegistroFotografico foto = RegistroFotografico.criar(
            auditavel, ocorrencia, armazenado.localizador(), legenda
        );
        return mapper.paraDto(fotos.saveAndFlush(foto));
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

    @Transactional(readOnly = true)
    public FotoDownloadDto buscarFoto(Long obraId, Long fotoId) {
        RegistroFotografico foto = obterFoto(obraId, fotoId);
        Resource resource = storage.carregar(foto.getArquivo());
        return mapper.paraDownload(foto, resource);
    }

    public void excluirFoto(Long obraId, Long fotoId) {
        auditoria.excluir(obterFoto(obraId, fotoId).getAuditavel());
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

    private RegistroDiario criarDiario(
        Long obraId,
        LocalDate data,
        Clima clima,
        String descricao,
        Set<Long> equipeIds
    ) {
        obras.exigirObra(obraId);
        if (diarios.buscarAtivoPorData(obraId, data).isPresent()) {
            throw new DiarioDuplicadoException();
        }
        Set<Long> equipe = validarEquipe(obraId, equipeIds);
        Auditavel auditavel = auditoria.criar(AcaoAuditoria.CRIACAO, null);
        RegistroDiario diario = RegistroDiario.criar(auditavel, obraId, data, clima, descricao, equipe);
        try {
            return diarios.saveAndFlush(diario);
        } catch (DataIntegrityViolationException e) {
            if (mensagemContem(e, "uk_registro_diario_obra_data_ativo")) {
                throw new DiarioDuplicadoException();
            }
            throw e;
        }
    }

    private OcorrenciaDto criarOcorrencia(
        RegistroDiario diario,
        CategoriaOcorrencia categoria,
        String descricao,
        LocalDateTime dataHora,
        ParalisacaoDto paralisacao
    ) {
        AlocacaoResumo autor = obterAutor(diario.getObraId());
        Auditavel auditavel = auditoria.criar(AcaoAuditoria.CRIACAO, null);
        Ocorrencia ocorrencia = Ocorrencia.criar(
            auditavel, diario, autor.alocacaoId(), dataHora, categoria, descricao
        );
        ocorrencia = ocorrencias.saveAndFlush(ocorrencia);
        if (paralisacao != null) {
            Paralisacao criada = paralisacoes.saveAndFlush(Paralisacao.criar(
                ocorrencia, paralisacao.inicio(), paralisacao.fim()
            ));
            ocorrencia.definirParalisacao(criada);
        }
        // recém-criada: ainda sem fotos; o autor já veio resolvido
        return mapper.paraDto(ocorrencia, List.of(), Map.of(autor.alocacaoId(), autor));
    }

    /**
     * Lock otimista (ADR-23): a versão enviada é a que o cliente leu. Se outra pessoa
     * salvou depois disso, a edição é recusada e o GlobalExceptionHandler responde 409.
     * A comparação explícita é necessária porque cada requisição carrega a entidade de
     * novo: o @Version sozinho só pegaria conflitos dentro da mesma transação.
     */
    private static void exigirVersaoAtual(Long atual, Long enviada) {
        if (!Objects.equals(atual, enviada)) {
            throw new OptimisticLockingFailureException(
                "Versão " + enviada + " desatualizada; a atual é " + atual);
        }
    }

    private Set<Long> validarEquipe(Long obraId, Set<Long> ids) {
        if (ids.isEmpty()) return Set.of();
        List<AlocacaoResumo> encontradas = obras.alocacoesAtivasPorIds(obraId, ids);
        if (encontradas.size() != ids.size()) {
            throw new RegraNegocioException("Equipe presente contém alocação inválida ou inativa");
        }
        return ids;
    }

    private AlocacaoResumo obterAutor(Long obraId) {
        return obras.alocacaoAtiva(obraId, CurrentUser.id())
            .orElseThrow(() -> new RegraNegocioException(
                "Usuário autenticado não está alocado ativamente na obra"
            ));
    }

    private RegistroDiario obterDiario(Long obraId, Long diarioId) {
        return diarios.buscar(obraId, diarioId)
            .orElseThrow(() -> new RecursoNaoEncontradoException("RegistroDiario", diarioId));
    }

    private Ocorrencia obterOcorrencia(Long obraId, Long ocorrenciaId) {
        return ocorrencias.buscar(obraId, ocorrenciaId)
            .orElseThrow(() -> new RecursoNaoEncontradoException("Ocorrencia", ocorrenciaId));
    }

    private RegistroFotografico obterFoto(Long obraId, Long fotoId) {
        return fotos.buscar(obraId, fotoId)
            .orElseThrow(() -> new RecursoNaoEncontradoException("RegistroFotografico", fotoId));
    }

    /**
     * Detalhe do diário: 1 consulta de ocorrências + 1 de fotos ativas + 1 busca em lote
     * dos nomes da equipe presente e dos autores (ADR-21), sem N+1.
     */
    private DiarioDto montarDiario(RegistroDiario diario) {
        List<Ocorrencia> lista = ocorrencias.listarPorDiario(diario.getId());
        return mapper.paraDto(diario, lista, fotos.listarPorDiario(diario.getId()), pessoasDe(diario, lista));
    }

    /** Nomes da equipe presente e dos autores das ocorrências, numa só chamada ao módulo obra. */
    private Map<Long, AlocacaoResumo> pessoasDe(RegistroDiario diario, List<Ocorrencia> lista) {
        Set<Long> ids = new HashSet<>(diario.getEquipePresenteIds());
        lista.forEach(o -> ids.add(o.getAlocacaoObraId()));
        return obras.resumos(ids);
    }

    private boolean mensagemContem(Throwable erro, String trecho) {
        Throwable atual = erro;
        while (atual != null) {
            if (atual.getMessage() != null && atual.getMessage().contains(trecho)) return true;
            atual = atual.getCause();
        }
        return false;
    }

    /** Diário duplicado no dia (RN-07): continua 422, mas a ocorrência rápida o reconhece. */
    static final class DiarioDuplicadoException extends RegraNegocioException {
        DiarioDuplicadoException() { super(MSG_DUPLICADO); }
    }
}
