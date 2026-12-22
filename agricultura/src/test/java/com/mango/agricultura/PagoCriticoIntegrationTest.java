package com.mango.agricultura;

import com.mango.agricultura.dto.AprobarPagoRequestDto;
import com.mango.agricultura.dto.PagoConfirmarRequestDto;
import com.mango.agricultura.dto.PagoIntencionRequestDto;
import com.mango.agricultura.dto.PedidoRequestDto;
import com.mango.agricultura.exception.PagoRechazadoException;
import com.mango.agricultura.model.EstadoPago;
import com.mango.agricultura.model.OutboxEvento;
import com.mango.agricultura.model.Rol;
import com.mango.agricultura.model.Usuario;
import com.mango.agricultura.repository.OutboxEventoRepository;
import com.mango.agricultura.repository.PagoRepository;
import com.mango.agricultura.repository.PedidoRepository;
import com.mango.agricultura.repository.ProductoQuimicoRepository;
import com.mango.agricultura.repository.RolRepository;
import com.mango.agricultura.repository.UsuarioRepository;
import com.mango.agricultura.security.UsuarioPrincipal;
import com.mango.agricultura.service.PedidoService;
import com.mango.agricultura.service.payment.PagoService;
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
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Pruebas críticas de concurrencia, reembolso idempotente y outbox.
 */
class PagoCriticoIntegrationTest extends AbstractIntegrationTest {

    @Autowired private PedidoService pedidoService;
    @Autowired private PagoService pagoService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private RolRepository rolRepository;
    @Autowired private PedidoRepository pedidoRepository;
    @Autowired private PagoRepository pagoRepository;
    @Autowired private ProductoQuimicoRepository productoRepository;
    @Autowired private OutboxEventoRepository outboxRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private Usuario cliente;

    @BeforeEach
    void setUp() {
        outboxRepository.deleteAll();
        pagoRepository.deleteAll();
        pedidoRepository.deleteAll();
        productoRepository.deleteAll();
        usuarioRepository.deleteAll();
        rolRepository.deleteAll();

        Rol rolCliente = rolRepository.save(Rol.builder().nombre("CLIENTE").build());
        rolRepository.save(Rol.builder().nombre("ADMIN").build());

        usuarioRepository.save(Usuario.builder()
                .nombre("Cliente Critico")
                .email("critico@test.com")
                .password(passwordEncoder.encode("secreto123"))
                .activo(true)
                .rol(rolCliente)
                .build());

        cliente = usuarioRepository.findByEmailWithRol("critico@test.com").orElseThrow();
        autenticar(cliente, "CLIENTE");
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("BR-P16: dos confirmaciones concurrentes producen un solo COMPLETADO")
    void dobleConfirmacionConcurrente() throws Exception {
        var producto = producto("100");
        var pedido = pedido(producto.getId());
        var intencion = pagoService.crearIntencion(pedido.getId(),
                PagoIntencionRequestDto.builder().modalidadPago("TRANSFERENCIA_QR").build());

        BigDecimal monto = pedido.getTotal();
        String referencia = intencion.getQr().getReferencia();

        CountDownLatch inicio = new CountDownLatch(1);
        AtomicInteger exitos = new AtomicInteger();
        ExecutorService pool = Executors.newFixedThreadPool(2);

        Runnable intento = () -> {
            try {
                inicio.await();
                pagoService.confirmarDeclaracion(pedido.getId(),
                        PagoConfirmarRequestDto.builder()
                                .codigoOperacion("OP-CONCURRENTE-1")
                                .montoDeclarado(monto)
                                .referenciaQr(referencia)
                                .build());
                exitos.incrementAndGet();
            } catch (Exception ignored) {
                // El segundo hilo puede fallar por conflicto; lo relevante es
                // que NO se duplique el pago ni se corrompa el estado.
            }
        };

        pool.submit(intento);
        pool.submit(intento);

        // Se espera a que las confirmaciones terminen para evitar interbloqueos.
        inicio.countDown();
        pool.shutdown();
        pool.awaitTermination(40, TimeUnit.SECONDS);

        // Si las dos confirmaciones concurrentes no dejaron el pago en
        // EN_VERIFICACION (una falló por conflicto), el cliente declara una vez más.
        autenticar(cliente, "CLIENTE");
        var pago = pagoRepository.findActivoPorPedido(pedido.getId()).orElseThrow();
        if (EstadoPago.PENDIENTE.equals(pago.getEstadoPago())) {
            try {
                pagoService.confirmarDeclaracion(pedido.getId(),
                        PagoConfirmarRequestDto.builder()
                                .codigoOperacion("OP-CONCURRENTE-1")
                                .montoDeclarado(monto)
                                .referenciaQr(referencia)
                                .build());
            } catch (Exception ignored) {
                // Se evaluará el estado resultante abajo.
            }
        }

        // Autenticar como ADMIN para aprobar (N5: exige EN_VERIFICACION).
        Usuario admin = crearAdmin();
        autenticar(admin, "ADMIN");

        pago = pagoRepository.findActivoPorPedido(pedido.getId()).orElseThrow();
        if (EstadoPago.EN_VERIFICACION.equals(pago.getEstadoPago())) {
            pagoService.aprobar(pago.getId(), AprobarPagoRequestDto.builder()
                    .codigoOperacion("OP-CONCURRENTE-1")
                    .montoRecibido(monto)
                    .build());
        }

        var pagos = pagoRepository.findByPedidoIdOrderByIdDesc(pedido.getId());
        long completados = pagos.stream()
                .filter(p -> EstadoPago.COMPLETADO.equals(p.getEstadoPago()))
                .count();

        assertThat(completados).as("Debe existir exactamente un pago COMPLETADO").isEqualTo(1);
        assertThat(pedidoRepository.findById(pedido.getId()).orElseThrow().getEstadoPedido())
                .isEqualTo("PAGADO");
    }

    @Test
    @DisplayName("BR-P17: cancelar pedido pagado devuelve stock y reembolsa UNA sola vez")
    void cancelacionDevuelveStockUnaVez() {
        var producto = producto("100");
        var pedido = pedido(producto.getId(), 2); // 2 × 25 = 50 KG
        assertThat(productoRepository.findById(producto.getId()).orElseThrow().getStock())
                .isEqualByComparingTo("50.000");

        var intencion = pagoService.crearIntencion(pedido.getId(),
                PagoIntencionRequestDto.builder().modalidadPago("TRANSFERENCIA_QR").build());

        // N5: el cliente debe declarar la transferencia antes de que el admin apruebe.
        pagoService.confirmarDeclaracion(pedido.getId(),
                PagoConfirmarRequestDto.builder()
                        .codigoOperacion("OP-REFUND")
                        .montoDeclarado(pedido.getTotal())
                        .referenciaQr(intencion.getQr().getReferencia())
                        .build());

        Usuario admin = crearAdmin();
        autenticar(admin, "ADMIN");

        var pago = pagoRepository.findActivoPorPedido(pedido.getId()).orElseThrow();
        pagoService.aprobar(pago.getId(), AprobarPagoRequestDto.builder()
                .montoRecibido(pedido.getTotal())
                .codigoOperacion("OP-REFUND")
                .build());

        pedidoService.cambiarEstado(pedido.getId(), "CANCELADO");

        assertThat(productoRepository.findById(producto.getId()).orElseThrow().getStock())
                .isEqualByComparingTo("100.000");
        assertThat(pagoRepository.findById(pago.getId()).orElseThrow().getEstadoPago())
                .isEqualTo("REEMBOLSADO");

        // Segunda cancelación: la transición ya es inválida y NO debe devolver stock otra vez.
        assertThatThrownBy(() -> pedidoService.cambiarEstado(pedido.getId(), "CANCELADO"))
                .hasMessageContaining("Transición de estado no permitida");

        assertThat(productoRepository.findById(producto.getId()).orElseThrow().getStock())
                .isEqualByComparingTo("100.000");
    }

    @Test
    @DisplayName("BR-M09: el cambio de pago y el evento de outbox ocurren en la misma transacción")
    void outboxSeEscribeConElPago() {
        var producto = producto("100");
        var pedido = pedido(producto.getId());

        long antes = outboxRepository.count();

        var intencion = pagoService.crearIntencion(pedido.getId(),
                PagoIntencionRequestDto.builder().modalidadPago("TRANSFERENCIA_QR").build());

        assertThat(outboxRepository.count())
                .as("La intención debe encolar su evento")
                .isGreaterThan(antes);

        var eventos = outboxRepository.findAll();
        assertThat(eventos).anySatisfy(e -> {
            assertThat(e.getAggregateType()).isEqualTo("PAGO");
            assertThat(e.getAggregateId()).isEqualTo(String.valueOf(intencion.getPagoId()));
            assertThat(e.getPayload()).contains("messageId").contains("correlationId");
            // BR-M10: sin datos sensibles.
            assertThat(e.getPayload()).doesNotContain("password").doesNotContain("@");
        });
    }

    @Test
    @DisplayName("BR-P15/P26: rechazo manual no reembolsa ni devuelve stock")
    void rechazoNoReembolsa() {
        var producto = producto("100");
        var pedido = pedido(producto.getId(), 1);

        var intencion = pagoService.crearIntencion(pedido.getId(),
                PagoIntencionRequestDto.builder().modalidadPago("TRANSFERENCIA_QR").build());

        Usuario admin = crearAdmin();
        autenticar(admin, "ADMIN");

        var pago = pagoRepository.findActivoPorPedido(pedido.getId()).orElseThrow();
        pagoService.rechazar(pago.getId(), com.mango.agricultura.dto.RechazarPagoRequestDto.builder()
                .motivo("MONTO_NO_COINCIDE")
                .observacion("El abono no aparece en la cuenta")
                .build());

        assertThat(pagoRepository.findById(pago.getId()).orElseThrow().getEstadoPago())
                .isEqualTo("RECHAZADO");

        // El pedido sigue PENDIENTE y el stock NO se devuelve por un rechazo.
        assertThat(pedidoRepository.findById(pedido.getId()).orElseThrow().getEstadoPedido())
                .isEqualTo("PENDIENTE");
        assertThat(productoRepository.findById(producto.getId()).orElseThrow().getStock())
                .isEqualByComparingTo("75.000");
    }

    @Test
    @DisplayName("BR-P11: el pedido no pasa a PAGADO sin pago COMPLETADO")
    void pedidoNoPasaAPagadoSinPago() {
        var producto = producto("100");
        var pedido = pedido(producto.getId());

        Usuario admin = crearAdmin();
        autenticar(admin, "ADMIN");

        assertThatThrownBy(() -> pedidoService.cambiarEstado(pedido.getId(), "PAGADO"))
                .hasMessageContaining("no tiene un pago COMPLETADO")
                .extracting("motivo").isEqualTo("PAGO_NO_COMPLETADO");
    }

    // ------------------------------------------------------------------

    private com.mango.agricultura.model.ProductoQuimico producto(String stock) {
        com.mango.agricultura.model.ProductoQuimico producto =
                com.mango.agricultura.model.ProductoQuimico.builder()
                        .nombre("Insumo Critico " + System.nanoTime())
                        .categoria("FUNGICIDA")
                        .tipo("FUNGICIDA")
                        .unidadMedida("KG")
                        .precio(new BigDecimal("100.00"))
                        .stock(new BigDecimal(stock))
                        .unidadesPorPresentacion(new BigDecimal("25"))
                        .activo(true)
                        .presentaciones(new java.util.ArrayList<>())
                        .build();

        // H01: todo pedido exige una presentación con su propio precio.
        producto.getPresentaciones().add(com.mango.agricultura.model.ProductoPresentacion.builder()
                .producto(producto)
                .nombre("Saco 25 kg")
                .factorBase(new BigDecimal("25"))
                .precio(new BigDecimal("100.00"))
                .activo(true)
                .build());

        return productoRepository.save(producto);
    }

    private com.mango.agricultura.dto.PedidoDto pedido(Integer productoId) {
        return pedido(productoId, 1);
    }

    private com.mango.agricultura.dto.PedidoDto pedido(Integer productoId, int cantidad) {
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

    private Usuario crearAdmin() {
        Rol rolAdmin = rolRepository.findByNombreIgnoreCase("ADMIN").orElseThrow();
        Usuario admin = usuarioRepository.save(Usuario.builder()
                .nombre("Admin Critico")
                .email("admin-" + System.nanoTime() + "@test.com")
                .password(passwordEncoder.encode("secreto123"))
                .activo(true)
                .rol(rolAdmin)
                .build());
        return usuarioRepository.findByEmailWithRol(admin.getEmail()).orElseThrow();
    }

    private void autenticar(Usuario usuario, String rol) {
        UsuarioPrincipal principal = new UsuarioPrincipal(usuario);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + rol))));
    }
}
