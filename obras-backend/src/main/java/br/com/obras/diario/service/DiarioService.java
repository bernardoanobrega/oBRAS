package br.com.obras.diario.service;

import br.com.obras.auditoria.domain.AcaoAuditoria;
import br.com.obras.auditoria.domain.Auditavel;
import br.com.obras.auditoria.service.AuditoriaService;
import br.com.obras.diario.domain.Clima;
import br.com.obras.diario.domain.Ocorrencia;
import br.com.obras.diario.domain.RegistroDiario;
import br.com.obras.diario.dto.AlterarDiarioDto;
import br.com.obras.diario.dto.DiarioDto;
import br.com.obras.diario.dto.DiarioResumoDto;
import br.com.obras.diario.dto.NovoDiarioDto;
import br.com.obras.diario.mapper.DiarioMapper;
import br.com.obras.diario.repository.ContagemOcorrencias;
import br.com.obras.diario.repository.OcorrenciaRepository;
import br.com.obras.diario.repository.RegistroDiarioRepository;
import br.com.obras.diario.repository.RegistroFotograficoRepository;
import br.com.obras.shared.exception.RecursoNaoEncontradoException;
import br.com.obras.shared.exception.RegraNegocioException;
import br.com.obras.shared.port.AlocacaoResumo;
import br.com.obras.shared.port.ObraEquipePort;
import br.com.obras.shared.security.CurrentUser;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Regras do registro diário (o dia da obra). Ocorrências e fotos têm os próprios
 * services ({@link OcorrenciaService}, {@link FotoService}), um por agregado (SRP).
 */
@Service
@Transactional
public class DiarioService {
    private static final String MSG_DUPLICADO = "Já existe registro para o dia";

    private final RegistroDiarioRepository diarios;
    private final OcorrenciaRepository ocorrencias;
    private final RegistroFotograficoRepository fotos;
    /** Obra e equipe vêm do módulo obra por port, sem importá-lo (ADR-21/22). */
    private final ObraEquipePort obras;
    private final AuditoriaService auditoria;
    private final DiarioMapper mapper;
    private final Clock clock;

    public DiarioService(
        RegistroDiarioRepository diarios,
        OcorrenciaRepository ocorrencias,
        RegistroFotograficoRepository fotos,
        ObraEquipePort obras,
        AuditoriaService auditoria,
        DiarioMapper mapper,
        Clock clock
    ) {
        this.diarios = diarios;
        this.ocorrencias = ocorrencias;
        this.fotos = fotos;
        this.obras = obras;
        this.auditoria = auditoria;
        this.mapper = mapper;
        this.clock = clock;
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
        VersaoOtimista.exigirAtual(diario.getVersao(), dto.versao());
        auditoria.registrar(diario.editar(
            dto.clima(), dto.descricao(), validarEquipe(obraId, dto.equipePresenteIds()),
            CurrentUser.id(), agora()
        ));
        return montarDiario(diarios.saveAndFlush(diario));
    }

    /**
     * Exclusão lógica em cascata (L36): o diário, as ocorrências ativas dele e as
     * fotos dessas ocorrências são marcados como excluídos, cada um com o próprio
     * registro de auditoria EXCLUSAO, na mesma transação. Nada é apagado do banco.
     */
    public void excluir(Long obraId, Long diarioId) {
        RegistroDiario diario = obterDiario(obraId, diarioId);
        Long usuarioId = CurrentUser.id();
        LocalDateTime agora = agora();
        // fotos primeiro: a consulta só enxerga fotos de ocorrências ainda ativas
        fotos.listarPorDiario(diarioId).forEach(f -> auditoria.registrar(f.excluir(usuarioId, agora)));
        ocorrencias.listarPorDiario(diarioId).forEach(o -> auditoria.registrar(o.excluir(usuarioId, agora)));
        auditoria.registrar(diario.excluir(usuarioId, agora));
        diarios.saveAndFlush(diario);
    }

    /**
     * Diário ativo do dia ou um novo, para a ocorrência rápida (L33). Só o
     * {@link OcorrenciaService} usa: por isso não é público.
     */
    RegistroDiario obterOuCriarDoDia(Long obraId, LocalDate data, Clima clima) {
        obras.exigirObra(obraId);
        RegistroDiario existente = diarios.buscarAtivoPorData(obraId, data).orElse(null);
        if (existente != null) return existente;
        if (clima == null) {
            throw new RegraNegocioException("Clima é obrigatório quando não existe diário no dia");
        }
        // D4: o diário nasce sem descrição; a descrição do dia não é o texto da ocorrência
        return criarDiario(obraId, data, clima, null, Set.of());
    }

    RegistroDiario obterDiario(Long obraId, Long diarioId) {
        return diarios.buscar(obraId, diarioId)
            .orElseThrow(() -> new RecursoNaoEncontradoException("RegistroDiario", diarioId));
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

    private Set<Long> validarEquipe(Long obraId, Set<Long> ids) {
        if (ids.isEmpty()) return Set.of();
        List<AlocacaoResumo> encontradas = obras.alocacoesAtivasPorIds(obraId, ids);
        if (encontradas.size() != ids.size()) {
            throw new RegraNegocioException("Equipe presente contém alocação inválida ou inativa");
        }
        return ids;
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

    private LocalDateTime agora() {
        return LocalDateTime.now(clock);
    }

    private static boolean mensagemContem(Throwable erro, String trecho) {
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
