package com.mango.agricultura.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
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
    }
}
