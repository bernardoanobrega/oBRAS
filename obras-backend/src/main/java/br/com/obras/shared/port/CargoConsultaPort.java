package br.com.obras.shared.port;

import java.util.List;
import java.util.Set;

/** Consultas a cargos para outros módulos. Implementada pelo módulo usuario (ADR-22: só records). */
public interface CargoConsultaPort {
    List<CargoResumo> buscarPorIds(Set<Long> ids);

    List<CargoResumo> listar();
}
