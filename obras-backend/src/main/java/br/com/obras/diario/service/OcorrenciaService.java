package br.com.obras.diario.service;

import br.com.obras.auditoria.domain.AcaoAuditoria;
import br.com.obras.auditoria.domain.Auditavel;
import br.com.obras.auditoria.service.AuditoriaService;
import br.com.obras.diario.domain.CategoriaOcorrencia;
import br.com.obras.diario.domain.Ocorrencia;
import br.com.obras.diario.domain.Paralisacao;
import br.com.obras.diario.domain.RegistroDiario;
import br.com.obras.diario.dto.AlterarOcorrenciaDto;
import br.com.obras.diario.dto.NovaOcorrenciaDto;
import br.com.obras.diario.dto.NovaOcorrenciaRapidaDto;
import br.com.obras.diario.dto.OcorrenciaDto;
import br.com.obras.diario.dto.ParalisacaoDto;
import br.com.obras.diario.mapper.DiarioMapper;
import br.com.obras.diario.repository.OcorrenciaRepository;
import br.com.obras.diario.repository.ParalisacaoRepository;
import br.com.obras.diario.repository.RegistroFotograficoRepository;
import br.com.obras.shared.exception.RecursoNaoEncontradoException;
import br.com.obras.shared.exception.RegraNegocioException;
import br.com.obras.shared.port.AlocacaoResumo;
import br.com.obras.shared.port.ObraEquipePort;
import br.com.obras.shared.security.CurrentUser;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Regras das ocorrências do diário e da paralisação ligada a elas. */
@Service
@Transactional
public class OcorrenciaService {
    private final OcorrenciaRepository ocorrencias;
    private final ParalisacaoRepository paralisacoes;
    private final RegistroFotograficoRepository fotos;
    private final DiarioService diarios;
    /** Obra e equipe vêm do módulo obra por port, sem importá-lo (ADR-21/22). */
    private final ObraEquipePort obras;
    private final AuditoriaService auditoria;
    private final DiarioMapper mapper;
    private final EntityManager em;
    private final TransactionTemplate transacao;
    private final Clock clock;

    public OcorrenciaService(
        OcorrenciaRepository ocorrencias,
        ParalisacaoRepository paralisacoes,
        RegistroFotograficoRepository fotos,
        DiarioService diarios,
        ObraEquipePort obras,
        AuditoriaService auditoria,
        DiarioMapper mapper,
        EntityManager em,
        PlatformTransactionManager transacoes,
        Clock clock
    ) {
        this.ocorrencias = ocorrencias;
        this.paralisacoes = paralisacoes;
        this.fotos = fotos;
        this.diarios = diarios;
        this.obras = obras;
        this.auditoria = auditoria;
        this.mapper = mapper;
        this.em = em;
        this.transacao = new TransactionTemplate(transacoes);
        this.clock = clock;
    }

    public OcorrenciaDto adicionar(Long obraId, Long diarioId, NovaOcorrenciaDto dto) {
        RegistroDiario diario = diarios.obterDiario(obraId, diarioId);
        return criarOcorrencia(diario, dto.categoria(), dto.descricao(), dto.dataHora(), dto.paralisacao());
    }

    public OcorrenciaDto editar(Long obraId, Long ocorrenciaId, AlterarOcorrenciaDto dto) {
        Ocorrencia ocorrencia = obter(obraId, ocorrenciaId);
        VersaoOtimista.exigirAtual(ocorrencia.getVersao(), dto.versao());
        boolean paralisacaoAlterada = atualizarParalisacao(ocorrencia, dto.paralisacao());

        auditoria.registrar(ocorrencia.editar(
            dto.dataHora(), dto.categoria(), dto.descricao(), paralisacaoAlterada,
            CurrentUser.id(), LocalDateTime.now(clock)
        ));
        Ocorrencia salva = ocorrencias.saveAndFlush(ocorrencia);
        // D3 (ADR-23): toda edição muda a versão, até a que só mexe na paralisação (outra tabela).
        // PESSIMISTIC_FORCE_INCREMENT aumenta na hora (o OPTIMISTIC só no commit, depois de a
        // resposta sair com a versão velha) e trava a linha até o fim da transação.
        em.lock(salva, LockModeType.PESSIMISTIC_FORCE_INCREMENT);
        return mapper.paraDto(salva, fotos.listarPorOcorrencia(salva.getId()),
            obras.resumos(List.of(salva.getAlocacaoObraId())));
    }

    /** Exclusão lógica da ocorrência e das fotos dela, cada uma auditada (L36). */
    public void excluir(Long obraId, Long ocorrenciaId) {
        Ocorrencia ocorrencia = obter(obraId, ocorrenciaId);
        Long usuarioId = CurrentUser.id();
        LocalDateTime agora = LocalDateTime.now(clock);
        fotos.listarPorOcorrencia(ocorrenciaId).forEach(f -> auditoria.registrar(f.excluir(usuarioId, agora)));
        auditoria.registrar(ocorrencia.excluir(usuarioId, agora));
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
    public OcorrenciaDto registrarRapida(Long obraId, NovaOcorrenciaRapidaDto dto) {
        try {
            return transacao.execute(status -> tentarRapida(obraId, dto));
        } catch (DiarioService.DiarioDuplicadoException corrida) {
            return transacao.execute(status -> tentarRapida(obraId, dto));
        }
    }

    /** Ocorrência ativa da obra; o {@link FotoService} usa para anexar fotos. */
    Ocorrencia obter(Long obraId, Long ocorrenciaId) {
        return ocorrencias.buscar(obraId, ocorrenciaId)
            .orElseThrow(() -> new RecursoNaoEncontradoException("Ocorrencia", ocorrenciaId));
    }

    private OcorrenciaDto tentarRapida(Long obraId, NovaOcorrenciaRapidaDto dto) {
        RegistroDiario diario = diarios.obterOuCriarDoDia(obraId, dto.data(), dto.clima());
        CategoriaOcorrencia categoria = dto.categoria() == null
            ? CategoriaOcorrencia.OUTRO
            : dto.categoria();
        return criarOcorrencia(diario, categoria, dto.descricao(), dto.dataHora(), null);
    }

    /** Cria, troca ou remove a paralisação; devolve se algo mudou (vai para a auditoria). */
    private boolean atualizarParalisacao(Ocorrencia ocorrencia, ParalisacaoDto nova) {
        Paralisacao atual = ocorrencia.getParalisacao();
        if (nova == null) {
            if (atual == null) return false;
            paralisacoes.delete(atual);
            ocorrencia.definirParalisacao(null);
            return true;
        }
        if (atual == null) {
            Paralisacao criada = paralisacoes.saveAndFlush(Paralisacao.criar(ocorrencia, nova.inicio(), nova.fim()));
            ocorrencia.definirParalisacao(criada);
            return true;
        }
        boolean mudou = !Objects.equals(nova.inicio(), atual.getInicio())
            || !Objects.equals(nova.fim(), atual.getFim());
        atual.editar(nova.inicio(), nova.fim());
        return mudou;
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
            auditavel, diario, autor.alocacaoId(), dataHora, categoria, descricao, LocalDateTime.now(clock)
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

    private AlocacaoResumo obterAutor(Long obraId) {
        return obras.alocacaoAtiva(obraId, CurrentUser.id())
            .orElseThrow(() -> new RegraNegocioException(
                "Usuário autenticado não está alocado ativamente na obra"
            ));
    }
}
