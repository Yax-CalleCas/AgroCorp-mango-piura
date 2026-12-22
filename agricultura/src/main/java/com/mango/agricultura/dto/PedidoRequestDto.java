package com.mango.agricultura.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PedidoRequestDto {

    /**
     * Solo lo utiliza un ADMIN para registrar el pedido a nombre de otro cliente.
     * Para un CLIENTE se ignora: el cliente se toma del token JWT.
     */
    private Integer clienteId;

    @NotEmpty(message = "El pedido debe contener al menos un producto químico")
    private List<ItemPedidoRequestDto> items;

    // --- N10: datos de entrega y comprobante ---

    /** RECOJO (en tienda) o ENVIO (a domicilio). Obligatorio. */
    private String modoEntrega;

    /** Dirección de entrega; obligatoria cuando modoEntrega = ENVIO. */
    @Size(max = 255, message = "La dirección no puede superar 255 caracteres")
    private String direccionEntrega;

    /** BOLETA (DNI) o FACTURA (RUC). Obligatorio. */
    private String tipoComprobante;

    /** DNI de 8 dígitos (BOLETA) o RUC de 11 dígitos (FACTURA). */
    private String documentoReceptor;

    /** Razón social del receptor; obligatoria para FACTURA. */
    @Size(max = 200, message = "La razón social no puede superar 200 caracteres")
    private String razonSocial;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ItemPedidoRequestDto {
        @NotNull(message = "El ID del producto es obligatorio")
        private Integer productoId;

        /** Presentaciones enteras; nunca fracciones. */
        @NotNull(message = "La cantidad es obligatoria")
        @Min(value = 1, message = "La cantidad debe ser un entero mayor a cero")
        private Integer cantidad;

        /**
         * Presentación comercial elegida (Saco 50 kg, Frasco 250 ml...).
         * Si es null se usa la presentación heredada del producto.
         */
        private Integer presentacionId;

        /** Constructor heredado (sin presentación) para pedidos y pruebas previas. */
        public ItemPedidoRequestDto(Integer productoId, Integer cantidad) {
            this.productoId = productoId;
            this.cantidad = cantidad;
        }
    }
}
