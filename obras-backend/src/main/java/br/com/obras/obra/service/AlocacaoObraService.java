package br.com.obras.obra.service;

import br.com.obras.obra.domain.AlocacaoObra;
import br.com.obras.obra.domain.Obra;
import br.com.obras.obra.dto.AlocacaoObraDto;
import br.com.obras.obra.dto.NovaAlocacaoDto;
import br.com.obras.obra.dto.UsuarioCandidatoDto;
import br.com.obras.obra.mapper.AlocacaoObraMapper;
import br.com.obras.obra.repository.AlocacaoObraRepository;
import br.com.obras.shared.exception.RecursoNaoEncontradoException;
import br.com.obras.shared.exception.RegraNegocioException;
import br.com.obras.shared.port.CargoConsultaPort;
import br.com.obras.shared.port.CargoResumo;
import br.com.obras.shared.port.UsuarioConsultaPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AlocacaoObraService {
    private final ObraService obras;
    private final AlocacaoObraRepository alocacoes;
    private final UsuarioConsultaPort usuarios;
    private final CargoConsultaPort cargos;
    private final AlocacaoObraMapper mapper;
    private final EquipeDados equipeDados;
    private final Clock clock;

    public AlocacaoObraService(ObraService obras, AlocacaoObraRepository alocacoes,
                               UsuarioConsultaPort usuarios, CargoConsultaPort cargos,
                               AlocacaoObraMapper mapper, EquipeDados equipeDados,
                               Clock clock) {
        this.obras = obras;
        this.alocacoes = alocacoes;
        this.usuarios = usuarios;
        this.cargos = cargos;
        this.mapper = mapper;
        this.equipeDados = equipeDados;
        this.clock = clock;
    }

    @Transactional
    public AlocacaoObraDto alocar(Long obraId, NovaAlocacaoDto dto) {
        Obra obra = obras.obterEntidade(obraId);
        if (!usuarios.estaAtivo(dto.usuarioId())) {
            throw new RegraNegocioException("Usuário inexistente ou inativo");
        }
        if (alocacoes.findAtivaPorUsuario(obraId, dto.usuarioId()).isPresent()) {
            throw new RegraNegocioException("Usuário já possui alocação ativa nesta obra");
        }
        Set<Long> ids = new HashSet<>(dto.cargoIds());
        if (ids.isEmpty()) {
            throw new RegraNegocioException("A alocação exige ao menos um cargo");
        }
        exigirCargosExistentes(ids);

        AlocacaoObra nova = AlocacaoObra.criar(obra, dto.usuarioId(), LocalDate.now(clock), ids);
        return paraDto(alocacoes.saveAndFlush(nova));
    }

    @Transactional
    public void encerrar(Long obraId, Long alocacaoId) {
        obras.obterEntidade(obraId);
        AlocacaoObra alocacao = alocacoes.buscarAtiva(obraId, alocacaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Alocação ativa da obra", alocacaoId));
        alocacao.encerrar(LocalDate.now(clock));
        alocacoes.save(alocacao);
    }

    @Transactional
    public AlocacaoObraDto atualizarCargos(Long obraId, Long alocacaoId, Set<Long> cargoIds) {
        obras.obterEntidade(obraId);
        if (cargoIds == null || cargoIds.isEmpty()) {
            throw new RegraNegocioException("A alocação exige ao menos um cargo");
        }
        AlocacaoObra alocacao = alocacoes.buscarAtiva(obraId, alocacaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Alocação ativa da obra", alocacaoId));
        exigirCargosExistentes(cargoIds);
        alocacao.substituirCargos(new HashSet<>(cargoIds));
        return paraDto(alocacoes.save(alocacao));
    }

    @Transactional(readOnly = true)
    public List<AlocacaoObraDto> listar(Long obraId) {
        obras.obterEntidade(obraId);
        List<AlocacaoObra> lista = alocacoes.listarPorObra(obraId);
        EquipeDados.Dados dados = equipeDados.de(lista);
        return lista.stream()
                .map(a -> mapper.paraDto(a, dados.nome(a), dados.cargosDe(a)))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<UsuarioCandidatoDto> candidatos(Long obraId) {
        obras.obterEntidade(obraId);
        Set<Long> jaAlocados = alocacoes.usuarioIdsAtivos(obraId);   // uma consulta, não uma por usuário
        return usuarios.listarAtivos().stream()
                .filter(usuario -> !jaAlocados.contains(usuario.id()))
                .map(usuario -> new UsuarioCandidatoDto(usuario.id(), usuario.nome()))
                .toList();
    }

    private void exigirCargosExistentes(Set<Long> ids) {
        Set<Long> encontrados = cargos.buscarPorIds(ids).stream()
                .map(CargoResumo::id)
                .collect(Collectors.toSet());
        if (!encontrados.equals(ids)) {
            throw new RecursoNaoEncontradoException("Cargo", ids.stream()
                    .filter(id -> !encontrados.contains(id)).toList());
        }
    }

    private AlocacaoObraDto paraDto(AlocacaoObra alocacao) {
        EquipeDados.Dados dados = equipeDados.de(List.of(alocacao));
        return mapper.paraDto(alocacao, dados.nome(alocacao), dados.cargosDe(alocacao));
    }
}
