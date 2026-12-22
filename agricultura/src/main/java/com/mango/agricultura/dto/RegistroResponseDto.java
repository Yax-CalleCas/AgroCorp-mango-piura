package com.mango.agricultura.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Respuesta neutra del registro (H15).
 *
 * <p>No distinguir entre correo nuevo y correo ya registrado evita la
 * enumeración de cuentas: el cuerpo y el status son idénticos, y no se emite
 * token en el registro.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RegistroResponseDto {

    private String mensaje;
}
