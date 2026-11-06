package com.mango.agricultura.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Idempotencia de consumidores (BR-M07).
 *
 * La clave es COMPUESTA (mensajeId, consumidor): el mismo evento llega a varias
 * colas y cada consumidor debe poder registrarlo una vez. Con PK solo en
 * mensajeId, el segundo consumidor chocaba contra la clave primaria.
 */
@Entity
@Table(name = "mensaje_procesado")
@IdClass(MensajeProcesado.Clave.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class MensajeProcesado {

    @Id
    @Column(name = "mensaje_id", length = 64)
    private String mensajeId;

    @Id
    @Column(name = "consumidor", length = 80)
    private String consumidor;

    @Column(name = "procesado_en", nullable = false)
    @Builder.Default
    private LocalDateTime procesadoEn = LocalDateTime.now();

    /** Clave compuesta. */
    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode
    public static class Clave implements Serializable {
        private String mensajeId;
        private String consumidor;
    }
}
