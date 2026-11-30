package br.com.obras.obra.service;

import br.com.obras.auditoria.domain.AcaoAuditoria;
import br.com.obras.auditoria.domain.Auditavel;
import br.com.obras.auditoria.domain.RegistroAuditoria;
import br.com.obras.auditoria.service.AuditoriaService;
import br.com.obras.obra.domain.AlocacaoObra;
import br.com.obras.obra.domain.Obra;
import br.com.obras.obra.dto.AtualizarObraDto;
import br.com.obras.obra.dto.EquipeMembroDto;
import br.com.obras.obra.dto.NovaObraDto;
import br.com.obras.obra.dto.ObraDto;
import br.com.obras.obra.mapper.EquipeMembroMapper;
import br.com.obras.obra.mapper.ObraMapper;
import br.com.obras.obra.repository.AlocacaoObraRepository;
import br.com.obras.obra.repository.ObraRepository;
import br.com.obras.shared.exception.RecursoNaoEncontradoException;
import br.com.obras.shared.exception.RegraNegocioException;
import br.com.obras.shared.port.AuditavelConsultaPort;
import br.com.obras.shared.port.UsuarioConsultaPort;
import br.com.obras.shared.security.AcaoPermissao;
import br.com.obras.shared.security.AutorizacaoPort;
import br.com.obras.shared.security.CurrentUser;
import br.com.obras.shared.security.ModuloSistema;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
public class ObraService {
    private final ObraRepository obras;
    private final AlocacaoObraRepository alocacoes;
    private final AutorizacaoPort autorizacao;
    private final ObraMapper mapper;
    private final EquipeMembroMapper equipeMapper;
    private final AuditoriaService auditoria;
    private final UsuarioConsultaPort usuarios;
    private final AuditavelConsultaPort auditaveis;
    private final EquipeDados equipeDados;
    private final Clock clock;

    public ObraService(
        ObraRepository obras,
        AlocacaoObraRepository alocacoes,
        AutorizacaoPort autorizacao,
        ObraMapper mapper,
        EquipeMembroMapper equipeMapper,
        AuditoriaService auditoria,
        UsuarioConsultaPort usuarios,
        AuditavelConsultaPort auditaveis,
        EquipeDados equipeDados,
        Clock clock
    ) {
        this.obras = obras;
        this.alocacoes = alocacoes;
        this.autorizacao = autorizacao;
        this.mapper = mapper;
        this.equipeMapper = equipeMapper;
        this.auditoria = auditoria;
        this.usuarios = usuarios;
        this.auditaveis = auditaveis;
        this.equipeDados = equipeDados;
        this.clock = clock;
    }

    @Transactional
    public ObraDto criar(NovaObraDto dto) {
        validarResponsavelAtivo(dto.responsavelId());
        Auditavel auditavel = auditoria.criar(AcaoAuditoria.CRIACAO, null);
        Obra obra = obras.save(mapper.paraEntidade(dto, auditavel));
        return paraDto(obra);
    }

    @Transactional
    public ObraDto atualizar(Long obraId, AtualizarObraDto dto) {
        return alterar(obraId, (obra, usuarioId, agora) -> obra.atualizarParametros(
                dto.nome(),
                dto.descricao(),
                dto.tipologia(),
                dto.endereco(),
                dto.inicioPrevisto(),
                dto.fimPrevisto(),
                dto.art(),
                usuarioId,
                agora
        ));
    }

    @Transactional
    public ObraDto definirResponsavel(Long obraId, Long responsavelId) {
        validarResponsavelAtivo(responsavelId);
        return alterar(obraId, (obra, usuarioId, agora) -> obra.definirResponsavel(responsavelId, usuarioId, agora));
    }

    @Transactional
    public ObraDto iniciar(Long obraId) {
        return alterar(obraId, (obra, usuarioId, agora) -> {
            boolean responsavelAtivo = obra.getResponsavelId() != null
                && usuarios.estaAtivo(obra.getResponsavelId());
            return obra.iniciar(responsavelAtivo, usuarioId, agora);
        });
    }

    @Transactional
    public ObraDto paralisar(Long obraId) {
        return alterar(obraId, Obra::paralisar);
    }

    @Transactional
    public ObraDto retomar(Long obraId) {
        return alterar(obraId, Obra::retomar);
    }

    @Transactional
    public ObraDto concluir(Long obraId) {
        return alterar(obraId, (obra, usuarioId, agora) -> {
            RegistroAuditoria registro = obra.concluir(usuarioId, agora);
            encerrarAlocacoesAtivas(obraId, agora.toLocalDate());
            return registro;
        });
    }

    @Transactional
    public ObraDto cancelar(Long obraId) {
        return alterar(obraId, (obra, usuarioId, agora) -> {
            RegistroAuditoria registro = obra.cancelar(usuarioId, agora);
            encerrarAlocacoesAtivas(obraId, agora.toLocalDate());
            return registro;
        });
    }

    /**
     * Roteiro comum a toda alteração de obra: carrega a obra, aplica a regra de negócio
     * (que fica na entidade e devolve o registro de auditoria), salva e audita na mesma
     * transação. Cada método público só diz qual regra aplicar.
     */
    private ObraDto alterar(Long obraId, RegraDeAlteracao regra) {
        Obra obra = obter(obraId);
        RegistroAuditoria registro = regra.aplicar(obra, CurrentUser.id(), LocalDateTime.now(clock));
        obras.save(obra);
        auditoria.registrar(registro);
        return paraDto(obra);
    }

    @FunctionalInterface
    private interface RegraDeAlteracao {
        RegistroAuditoria aplicar(Obra obra, Long usuarioId, LocalDateTime agora);
    }

    private void encerrarAlocacoesAtivas(Long obraId, LocalDate hoje) {
        List<AlocacaoObra> ativas = alocacoes.findEquipeAtiva(obraId);
        for (AlocacaoObra alocacao : ativas) {
            if (alocacao.estaAtiva()) {
                alocacao.encerrar(hoje);
            }
        }
        alocacoes.saveAll(ativas);
    }

    @Transactional(readOnly = true)
    public List<ObraDto> listar() {
        Long usuarioId = CurrentUser.id();
        if (!usuarios.estaAtivo(usuarioId)) {
            throw new AccessDeniedException("Usuário inativo");
        }

        boolean global = autorizacao.possuiPermissao(usuarioId, null,
            ModuloSistema.DETALHES_OBRA, AcaoPermissao.VISUALIZAR);
        List<Obra> permitidas = global
            ? obras.listarAtivas()
            : obras.obrasPorAlocacaoAtiva(usuarioId).stream()
                .filter(o -> autorizacao.possuiPermissao(usuarioId, o.getId(),
                    ModuloSistema.DETALHES_OBRA, AcaoPermissao.VISUALIZAR))
                .toList();

        return permitidas.stream().map(this::paraDto).toList();
    }

    @Transactional(readOnly = true)
    public ObraDto buscar(Long obraId) {
        return paraDto(obter(obraId));
    }

    @Transactional(readOnly = true)
    public List<EquipeMembroDto> equipe(Long obraId) {
        obter(obraId);
        List<AlocacaoObra> ativas = alocacoes.findEquipeAtiva(obraId);
        EquipeDados.Dados dados = equipeDados.de(ativas);
        return ativas.stream()
            .map(a -> equipeMapper.paraDto(a, dados.nome(a), dados.cargosDe(a)))
            .toList();
    }

    /** Só para classes do pacote obra.service: entidade não sai do módulo. */
    @Transactional(readOnly = true)
    Obra obterEntidade(Long obraId) {
        return obter(obraId);
    }

    @Transactional(readOnly = true)
    Optional<AlocacaoObra> alocacaoAtiva(Long obraId, Long usuarioId) {
        obter(obraId);
        return alocacoes.findAtivaPorUsuario(obraId, usuarioId);
    }

    @Transactional(readOnly = true)
    List<AlocacaoObra> alocacoesAtivasPorIds(Long obraId, Set<Long> ids) {
        obter(obraId);
        if (ids.isEmpty()) return List.of();
        return alocacoes.findAtivasPorIds(obraId, ids);
    }

    private ObraDto paraDto(Obra obra) {
        String nome = obra.getResponsavelId() == null
            ? null : usuarios.nome(obra.getResponsavelId()).orElse(null);
        return mapper.paraDto(obra, nome);
    }

    private void validarResponsavelAtivo(Long responsavelId) {
        if (responsavelId != null && !usuarios.estaAtivo(responsavelId)) {
            throw new RegraNegocioException("Responsável deve ser um usuário ativo");
        }
    }

    private Obra obter(Long obraId) {
        Obra obra = obras.buscarAtiva(obraId)
            .orElseThrow(() -> new RecursoNaoEncontradoException("Obra", obraId));
        Auditavel auditavel = auditaveis.buscar(obra.getAuditavelId())
            .orElseThrow(() -> new RegraNegocioException("A obra exige um registro auditável ativo"));
        obra.hidratarAuditavel(auditavel);
        return obra;
    }
}
