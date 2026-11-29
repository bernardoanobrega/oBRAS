package br.com.obras.usuario.service;

import br.com.obras.shared.port.CargoConsultaPort;
import br.com.obras.shared.port.CargoResumo;
import br.com.obras.usuario.domain.Cargo;
import br.com.obras.usuario.repository.CargoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
public class CargoConsultaService implements CargoConsultaPort {
    private final CargoRepository cargos;

    public CargoConsultaService(CargoRepository cargos) {
        this.cargos = cargos;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CargoResumo> buscarPorIds(Set<Long> ids) {
        if (ids == null || ids.isEmpty()) return List.of();
        return cargos.findAllById(ids).stream().map(CargoConsultaService::resumo).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CargoResumo> listar() {
        return cargos.findAll().stream().map(CargoConsultaService::resumo).toList();
    }

    private static CargoResumo resumo(Cargo c) {
        return new CargoResumo(c.getId(), c.getNome());
    }
}
