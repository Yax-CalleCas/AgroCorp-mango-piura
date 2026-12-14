package com.mango.agricultura.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Etapa fenológica del ciclo de cultivo de una variedad.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EtapaFenologicaDto {

    private Integer id;
    private Integer variedadId;
    private String nombreVariedad;
    private String nombreEtapa;
    /** Código operativo estable (BR-FLO01), anulable. */
    private String codigo;
    /** ESTRES_NECESARIO o ENERGIA_BALANCE. */
    private String faseFisiologica;
    private String descripcion;
    private String recomendacionesRiego;
    private Integer orden;
    private Integer diasDuracion;
}
