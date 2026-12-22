package com.mango.agricultura.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * Alta o edición de un producto químico del catálogo.
 *
 * Las longitudes coinciden con las columnas para que la validación devuelva
 * 400 y nunca un 500 por truncamiento de PostgreSQL.
 *
 * Semántica de las listas (BR-P / hallazgo b):
 *   null → no modificar
 *   []   → vaciar
 *   [ids]→ reemplazar
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductoRequestDto {

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 100, message = "El nombre no puede superar 100 caracteres")
    private String nombre;

    @Size(max = 50, message = "El tipo no puede superar 50 caracteres")
    private String tipo;

    @Size(max = 40, message = "La categoría no puede superar 40 caracteres")
    private String categoria;

    @Size(max = 150, message = "La composición no puede superar 150 caracteres")
    private String composicion;

    @Size(max = 80, message = "La presentación no puede superar 80 caracteres")
    private String presentacion;

    @Size(max = 60, message = "El tamaño de presentación no puede superar 60 caracteres")
    private String tamanioPresentacion;

    @Size(max = 40, message = "La presentación principal no puede superar 40 caracteres")
    private String presentacionPrincipal;

    @Size(max = 10, message = "La unidad de medida no puede superar 10 caracteres")
    private String unidadMedida;

    @Size(max = 255, message = "La dosis recomendada no puede superar 255 caracteres")
    private String dosisRecomendada;

    @Size(max = 50, message = "La etapa fisiológica no puede superar 50 caracteres")
    private String etapaFisiologicaIdeal;

    private String descripcion;

    @NotNull(message = "El precio es obligatorio")
    @DecimalMin(value = "0.00", message = "El precio no puede ser negativo")
    @DecimalMax(value = "99999999.99", message = "El precio no puede superar 99,999,999.99")
    @Digits(integer = 8, fraction = 2, message = "El precio admite como máximo 2 decimales")
    private BigDecimal precio;

    @NotNull(message = "El stock es obligatorio")
    @DecimalMin(value = "0.000", message = "El stock no puede ser negativo")
    @DecimalMax(value = "999999999.999", message = "El stock no puede superar 999,999,999.999")
    @Digits(integer = 9, fraction = 3, message = "El stock admite como máximo 3 decimales")
    private BigDecimal stock;

    /**
     * Unidades base por presentación completa. Si es null se asume 1.
     * Debe ser >= 0.001 cuando se informa.
     */
    @DecimalMin(value = "0.001", message = "Las unidades por presentación deben ser al menos 0.001")
    @DecimalMax(value = "999999999.999", message = "Las unidades por presentación son demasiado grandes")
    @Digits(integer = 9, fraction = 3, message = "El factor admite como máximo 3 decimales")
    private BigDecimal unidadesPorPresentacion;

    @Size(max = 500, message = "La URL de imagen no puede superar 500 caracteres")
    private String imagenUrl;

    // --- Bloque 4: ficha técnica y datos regulatorios ---

    @Size(max = 150, message = "El ingrediente activo no puede superar 150 caracteres")
    private String ingredienteActivo;

    @Size(max = 60, message = "El registro SENASA no puede superar 60 caracteres")
    private String registroSenasa;

    @Size(max = 20, message = "La categoría tóxica no puede superar 20 caracteres")
    private String categoriaToxica;

    @jakarta.validation.constraints.Min(value = 0, message = "El periodo de carencia no puede ser negativo")
    @jakarta.validation.constraints.Max(value = 365, message = "El periodo de carencia no puede superar 365 días")
    private Integer periodoCarenciaDias;

    @Size(max = 500, message = "La URL de ficha técnica no puede superar 500 caracteres")
    private String fichaTecnicaUrl;

    @Size(max = 500, message = "La URL de hoja de seguridad no puede superar 500 caracteres")
    private String hojaSeguridadUrl;

    @Size(max = 40, message = "El tipo de aplicación no puede superar 40 caracteres")
    private String tipoAplicacion;

    /** IDs de plagas/enfermedades que combate. null = no modificar. */
    private List<Integer> plagasIds;

    /** IDs de etapas fenológicas en las que se recomienda. null = no modificar. */
    private List<Integer> etapasIds;

    /**
     * Presentaciones comerciales. null = no modificar; [] = dejar solo la
     * presentación heredada; lista = reemplazar las presentaciones actuales.
     */
    private List<PresentacionRequestDto> presentaciones;
}
