package br.com.obras.usuario.service;

import br.com.obras.shared.exception.RecursoNaoEncontradoException;
import br.com.obras.shared.exception.RegraNegocioException;
import br.com.obras.shared.port.UsuarioConsultaPort;
import br.com.obras.shared.port.UsuarioResumo;
import br.com.obras.usuario.domain.Permissao;
import br.com.obras.usuario.domain.Usuario;
import br.com.obras.usuario.dto.AtualizarUsuarioDto;
import br.com.obras.usuario.dto.DefinirPermissaoDto;
import br.com.obras.usuario.dto.NovoUsuarioDto;
import br.com.obras.usuario.dto.PermissaoIndividualDto;
import br.com.obras.usuario.dto.UsuarioDto;
import br.com.obras.usuario.mapper.UsuarioMapper;
import br.com.obras.usuario.repository.PermissaoRepository;
import br.com.obras.usuario.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class UsuarioService implements UsuarioConsultaPort {
    private final UsuarioRepository usuarios;
    private final PermissaoRepository permissoes;
    private final PasswordEncoder encoder;
    private final UsuarioMapper mapper;

    public UsuarioService(UsuarioRepository usuarios, PermissaoRepository permissoes,
                          PasswordEncoder encoder, UsuarioMapper mapper) {
        this.usuarios = usuarios;
        this.permissoes = permissoes;
        this.encoder = encoder;
        this.mapper = mapper;
    }

    @Transactional
    public UsuarioDto criar(NovoUsuarioDto dto) {
        if (usuarios.existsByCredencialLogin(dto.login())) {
            throw new RegraNegocioException("Login já utilizado");
        }
        Usuario u = Usuario.cadastrar(dto.nome(), dto.login(), encoder.encode(dto.senha()));
        return mapper.paraDto(usuarios.save(u));
    }

    @Transactional(readOnly = true)
    public List<UsuarioDto> listar() {
        return usuarios.findAll().stream().map(mapper::paraDto).toList();
    }

    @Transactional(readOnly = true)
    public UsuarioDto buscar(Long id) { return mapper.paraDto(obter(id)); }

    @Transactional
    public UsuarioDto atualizar(Long id, AtualizarUsuarioDto dto) {
        Usuario u = obter(id);
        u.atualizarDados(dto.nome());
        return mapper.paraDto(u);
    }

    @Transactional
    public UsuarioDto desativar(Long id) {
        Usuario u = obter(id);
        u.desativar();
        return mapper.paraDto(u);
    }

    @Transactional
    public void definirPermissao(Long id, DefinirPermissaoDto dto) {
        Usuario u = obter(id);
        Permissao p = permissoes.findByModuloAndAcao(dto.modulo(), dto.acao())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Permissão", dto.modulo() + ":" + dto.acao()));
        u.definirPermissao(p, dto.concedida());
    }

    @Override
    @Transactional(readOnly = true)
    public boolean estaAtivo(Long usuarioId) {
        return usuarios.findById(usuarioId)
                .map(Usuario::estaAtivo)
                .orElse(false);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<String> nome(Long usuarioId) {
        return usuarios.findById(usuarioId).map(Usuario::getNome);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, String> nomes(Set<Long> usuarioIds) {
        if (usuarioIds == null || usuarioIds.isEmpty()) return Map.of();
        return usuarios.findAllById(usuarioIds).stream()
                .collect(Collectors.toMap(Usuario::getId, Usuario::getNome));
    }

    @Override
    @Transactional(readOnly = true)
    public List<UsuarioResumo> listarAtivos() {
        return usuarios.findAll().stream()
                .filter(Usuario::estaAtivo)
                .map(u -> new UsuarioResumo(u.getId(), u.getNome()))
                .toList();
    }

    private Usuario obter(Long id) {
        return usuarios.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Usuário", id));
    }

    @Transactional(readOnly = true)
    public List<PermissaoIndividualDto> listarPermissoesIndividuais(Long id) {
        return obter(id).getPermissoes().stream()
                .map(pu -> new PermissaoIndividualDto(pu.getPermissao().getModulo(),
                        pu.getPermissao().getAcao(), pu.isConcedida()))
                .toList();
    }
}
