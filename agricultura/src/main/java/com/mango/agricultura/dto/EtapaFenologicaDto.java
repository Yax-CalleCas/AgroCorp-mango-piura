package com.mango.agricultura.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Etapa fenológica del ciclo de cultivo de una variedad.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.ALWAYS)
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
    /** URL de la ilustración de la etapa; null si no hay imagen registrada. */
    private String imagenUrl;
    /** Recomendaciones clave para el agricultor; null si no hay registro. */
    private String recomendacionesGenerales;
    /** Errores comunes a evitar en la etapa; null si no hay registro. */
    private String erroresComunes;
    /** IDs de los insumos vinculados a la etapa (siempre lista, nunca null). */
    private List<Integer> insumosRecomendados;
}
