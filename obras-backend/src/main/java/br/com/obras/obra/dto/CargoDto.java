package br.com.obras.obra.dto;

import br.com.obras.shared.port.CargoResumo;

public record CargoDto(Long id, String nome) {
    public static CargoDto de(CargoResumo cargo) {
        return new CargoDto(cargo.id(), cargo.nome());
    }
}
