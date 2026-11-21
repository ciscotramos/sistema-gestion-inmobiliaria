package com.inmobiliaria.backend.mapper;

import com.inmobiliaria.backend.dto.ComisionResponseDTO;
import com.inmobiliaria.backend.model.Comision;

public final class ComisionMapper {

    private ComisionMapper() {}

    public static ComisionResponseDTO toDTO(Comision comision) {
        if (comision == null) {
            return null;
        }
        return new ComisionResponseDTO(comision);
    }
}
