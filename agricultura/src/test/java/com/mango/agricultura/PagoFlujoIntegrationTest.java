package com.mango.agricultura;

import com.mango.agricultura.dto.PagoConfirmarRequestDto;
import com.mango.agricultura.dto.PagoIntencionRequestDto;
import com.mango.agricultura.dto.PagoIntencionResponseDto;
import com.mango.agricultura.dto.PedidoRequestDto;
import com.mango.agricultura.exception.PagoRechazadoException;
import com.mango.agricultura.model.Rol;
import com.mango.agricultura.model.Usuario;
import com.mango.agricultura.repository.PagoRepository;
import com.mango.agricultura.repository.PedidoRepository;
import com.mango.agricultura.repository.ProductoQuimicoRepository;
import com.mango.agricultura.repository.RolRepository;
import com.mango.agricultura.repository.UsuarioRepository;
import com.mango.agricultura.security.UsuarioPrincipal;
import com.mango.agricultura.service.payment.PagoService;
import com.mango.agricultura.service.PedidoService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Flujo completo de pago con QR sobre PostgreSQL real.
 */
class PagoFlujoIntegrationTest extends AbstractIntegrationTest {

    @Autowired private PedidoService pedidoService;
    @Autowired private PagoService pagoService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private RolRepository rolRepository;
    @Autowired private PedidoRepository pedidoRepository;
    @Autowired private PagoRepository pagoRepository;
    @Autowired private ProductoQuimicoRepository productoRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private Usuario cliente;

    @BeforeEach
    void setUp() {
        pagoRepository.deleteAll();
        pedidoRepository.deleteAll();
        productoRepository.deleteAll();
        usuarioRepository.deleteAll();
        rolRepository.deleteAll();

        Rol rolCliente = rolRepository.save(Rol.builder().nombre("CLIENTE").build());
        rolRepository.save(Rol.builder().nombre("ADMIN").build());

        cliente = usuarioRepository.save(Usuario.builder()
                .nombre("Cliente IT")
                .email("cliente-it@test.com")
                .password(passwordEncoder.encode("secreto123"))
                .activo(true)
                .rol(rolCliente)
                .build());

        // Recargar con el rol inicializado: el proxy lazy muere al cerrar la sesión.
        cliente = usuarioRepository.findByEmailWithRol("cliente-it@test.com").orElseThrow();
        autenticar(cliente, "CLIENTE");
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Pedido → intención QR → declarar pago → EN_VERIFICACION (nunca PAGADO solo)")
    void flujoCompletoDeclaracion() {
        var producto = crearProducto("100");
        var pedido = crearPedido(producto.getId(), 1);

        PagoIntencionResponseDto intencion = pagoService.crearIntencion(pedido.getId(),
                PagoIntencionRequestDto.builder().modalidadPago("TRANSFERENCIA_QR").build());

        assertThat(intencion.getEstadoPago()).isEqualTo("PENDIENTE");
        assertThat(intencion.getMontoEsperado()).isEqualByComparingTo(pedido.getTotal());
        assertThat(intencion.getQr().getImagenBase64()).isNotBlank();
        assertThat(intencion.getQr().getReferencia()).startsWith("QR-");

        var declarado = pagoService.confirmarDeclaracion(pedido.getId(),
                PagoConfirmarRequestDto.builder()
                        .codigoOperacion("OP-IT-001")
                        .montoDeclarado(pedido.getTotal())
                        .referenciaQr(intencion.getQr().getReferencia())
                        .build());

        assertThat(declarado.getEstadoPago()).isEqualTo("EN_VERIFICACION");
        assertThat(declarado.getEventos()).isNotEmpty();

        // BR-P11: el pedido NO se marca PAGADO con una declaración.
        var recargado = pedidoRepository.findById(pedido.getId()).orElseThrow();
        assertThat(recargado.getEstadoPedido()).isEqualTo("PENDIENTE");
    }

    @Test
    @DisplayName("Monto distinto al total → 409 MONTO_NO_COINCIDE y pedido sigue PENDIENTE")
    void montoDistintoRechazado() {
        var producto = crearProducto("100");
        var pedido = crearPedido(producto.getId(), 1);
        var intencion = pagoService.crearIntencion(pedido.getId(),
                PagoIntencionRequestDto.builder().modalidadPago("TRANSFERENCIA_QR").build());

        assertThatThrownBy(() -> pagoService.confirmarDeclaracion(pedido.getId(),
                PagoConfirmarRequestDto.builder()
                        .codigoOperacion("OP-IT-002")
                        .montoDeclarado(pedido.getTotal().subtract(new BigDecimal("1.00")))
                        .referenciaQr(intencion.getQr().getReferencia())
                        .build()))
                .isInstanceOf(PagoRechazadoException.class)
                .satisfies(ex -> assertThat(((PagoRechazadoException) ex).getMotivo())
                        .isEqualTo("MONTO_NO_COINCIDE"));

        assertThat(pedidoRepository.findById(pedido.getId()).orElseThrow().getEstadoPedido())
                .isEqualTo("PENDIENTE");
    }

    @Test
    @DisplayName("PAGO_EN_TIENDA deja pedido PENDIENTE y pago PENDIENTE")
    void pagoEnTiendaNoMarcaPagado() {
        var producto = crearProducto("50");
        var pedido = crearPedido(producto.getId(), 1);

        var intencion = pagoService.crearIntencion(pedido.getId(),
                PagoIntencionRequestDto.builder().modalidadPago("PAGO_EN_TIENDA").build());

        assertThat(intencion.getEstadoPago()).isEqualTo("PENDIENTE");
        assertThat(intencion.getInstrucciones()).contains("NO PAGADO");
        assertThat(intencion.getQr()).isNull();

        assertThat(pedidoRepository.findById(pedido.getId()).orElseThrow().getEstadoPedido())
                .isEqualTo("PENDIENTE");
    }

    @Test
    @DisplayName("Reintento tras rechazo permitido: RECHAZADO no bloquea un pago nuevo")
    void reintentoTrasRechazoPermitido() {
        var producto = crearProducto("80");
        var pedido = crearPedido(producto.getId(), 1);

        var primera = pagoService.crearIntencion(pedido.getId(),
                PagoIntencionRequestDto.builder().modalidadPago("TRANSFERENCIA_QR").build());

        assertThatThrownBy(() -> pagoService.confirmarDeclaracion(pedido.getId(),
                PagoConfirmarRequestDto.builder()
                        .codigoOperacion("OP-RECHAZO")
                        .montoDeclarado(new BigDecimal("1.00"))
                        .referenciaQr(primera.getQr().getReferencia())
                        .build()))
                .isInstanceOf(PagoRechazadoException.class);

        // Un nuevo intento debe crear otro pago activo sin violar el índice único.
        var segunda = pagoService.crearIntencion(pedido.getId(),
                PagoIntencionRequestDto.builder().modalidadPago("TRANSFERENCIA_QR").build());

        assertThat(segunda.getPagoId()).isNotEqualTo(primera.getPagoId());
        assertThat(segunda.getEstadoPago()).isEqualTo("PENDIENTE");
    }

    @Test
    @DisplayName("H08: el detalle con pagos no lanza MultipleBagFetchException")
    void detalleConPagosNoFalla() {
        var producto = crearProducto("40");
        var pedido = crearPedido(producto.getId(), 1);

        pagoService.crearIntencion(pedido.getId(),
                PagoIntencionRequestDto.builder().modalidadPago("TRANSFERENCIA_QR").build());

        // Antes: JOIN FETCH de detalles + pagos → HibernateException.
        var estado = pagoService.obtenerEstado(pedido.getId());
        assertThat(estado).isNotNull();

        var detalle = pedidoService.obtenerPorId(pedido.getId());
        assertThat(detalle.getDetalles()).isNotEmpty();
        assertThat(detalle.getPago()).isNotNull();
    }

    @Test
    @DisplayName("Modalidad no permitida → 400 MODALIDAD_INVALIDA")
    void modalidadInvalida() {
        var producto = crearProducto("30");
        var pedido = crearPedido(producto.getId(), 1);

        assertThatThrownBy(() -> pagoService.crearIntencion(pedido.getId(),
                PagoIntencionRequestDto.builder().modalidadPago("YAPE").build()))
                .hasMessageContaining("Modalidad de pago no admitida");
    }

    // ------------------------------------------------------------------

    private com.mango.agricultura.model.ProductoQuimico crearProducto(String stock) {
        com.mango.agricultura.model.ProductoQuimico producto =
                com.mango.agricultura.model.ProductoQuimico.builder()
                        .nombre("Insumo IT " + System.nanoTime())
                        .tipo("FUNGICIDA")
                        .categoria("FUNGICIDA")
                        .unidadMedida("KG")
                        .precio(new BigDecimal("100.00"))
                        .stock(new BigDecimal(stock))
                        .unidadesPorPresentacion(BigDecimal.ONE)
                        .activo(true)
                        .presentaciones(new java.util.ArrayList<>())
                        .build();

        // H01: el pedido exige una presentación con precio propio.
        producto.getPresentaciones().add(com.mango.agricultura.model.ProductoPresentacion.builder()
                .producto(producto)
                .nombre("Unidad")
                .factorBase(BigDecimal.ONE)
                .precio(new BigDecimal("100.00"))
                .activo(true)
                .build());

        return productoRepository.save(producto);
    }

    private com.mango.agricultura.dto.PedidoDto crearPedido(Integer productoId, int cantidad) {
        com.mango.agricultura.model.ProductoQuimico producto =
                productoRepository.findByIdConPresentaciones(productoId).orElseThrow();
        Integer presentacionId = producto.getPresentaciones().get(0).getId();

        return pedidoService.registrar(PedidoRequestDto.builder()
                .modoEntrega("RECOJO")
                .tipoComprobante("BOLETA")
                .documentoReceptor("12345678")
                .items(List.of(new PedidoRequestDto.ItemPedidoRequestDto(
                        productoId, cantidad, presentacionId)))
                .build());
    }

    private void autenticar(Usuario usuario, String rol) {
        UsuarioPrincipal principal = new UsuarioPrincipal(usuario);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + rol))));
    }
}
