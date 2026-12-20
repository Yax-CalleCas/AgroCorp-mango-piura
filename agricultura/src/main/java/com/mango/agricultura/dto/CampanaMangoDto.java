package com.mango.agricultura.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Respuesta de {@code GET /api/etapas/campana-mango}.
 * Envuelve las etapas de la campaña para poder ampliar el contrato sin romper
 * el arreglo que ya consumen otros endpoints del catálogo.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CampanaMangoDto {

    private List<EtapaFenologicaDto> etapas;
}
