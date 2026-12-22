package com.mango.agricultura.service.impl;

import com.mango.agricultura.config.PedidoProperties;
import com.mango.agricultura.dto.PedidoRequestDto;
import com.mango.agricultura.exception.BusinessException;
import com.mango.agricultura.exception.StockInsuficienteException;
import com.mango.agricultura.mapper.PedidoMapper;
import com.mango.agricultura.model.Pedido;
import com.mango.agricultura.model.ProductoPresentacion;
import com.mango.agricultura.model.ProductoQuimico;
import com.mango.agricultura.model.Rol;
import com.mango.agricultura.model.Usuario;
import com.mango.agricultura.repository.PedidoRepository;
import com.mango.agricultura.repository.ProductoQuimicoRepository;
import com.mango.agricultura.repository.UsuarioRepository;
import com.mango.agricultura.security.UsuarioPrincipal;
import com.mango.agricultura.service.StockService;
import com.mango.agricultura.service.messaging.OutboxService;
import com.mango.agricultura.service.payment.PagoService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Lógica de negocio del pedido: IGV, totales y consumo de stock en unidad base.
 */
@ExtendWith(MockitoExtension.class)
class PedidoServiceImplTest {

    @Mock
    private PedidoRepository pedidoRepository;
    @Mock
    private ProductoQuimicoRepository productoRepository;
    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private OutboxService outboxService;
    @Mock
    private PagoService pagoService;

    private PedidoServiceImpl pedidoService;
    private Usuario cliente;

    @BeforeEach
    void setUp() {
        PedidoProperties properties = new PedidoProperties();
        properties.setIgv(new BigDecimal("0.18"));
        properties.setExpiracionHoras(24);

        StockService stockService = new StockService(productoRepository, outboxService);

        pedidoService = new PedidoServiceImpl(
                pedidoRepository,
                productoRepository,
                usuarioRepository,
                new PedidoMapper(),
                properties,
                stockService,
                outboxService,
                pagoService);

        cliente = Usuario.builder()
                .id(7)
                .nombre("Cliente Test")
                .email("cliente@test.com")
                .password("x")
                .activo(true)
                .rol(Rol.builder().id(2).nombre("CLIENTE").build())
                .build();

        UsuarioPrincipal principal = new UsuarioPrincipal(cliente);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        principal, null,
                        List.of(new SimpleGrantedAuthority("ROLE_CLIENTE"))));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Calcula subtotal, IGV 18% y total con redondeo a 2 decimales")
    void calculaSubtotalIgvYTotal() {
        ProductoQuimico producto = producto(1, "Fungicida", "45.90", "10", "1");
        prepararGuardado(cliente, producto);

        PedidoRequestDto request = PedidoRequestDto.builder()
                .modoEntrega("RECOJO")
                .tipoComprobante("BOLETA")
                .documentoReceptor("12345678")
                .items(List.of(item(1, 3)))
                .build();

        var resultado = pedidoService.registrar(request);

        // 45.90 * 3 = 137.70 | IGV 18% = 24.79 | TOTAL = 162.49
        assertThat(resultado.getSubtotal()).isEqualByComparingTo("137.70");
        assertThat(resultado.getIgv()).isEqualByComparingTo("24.79");
        assertThat(resultado.getTotal()).isEqualByComparingTo("162.49");
        assertThat(resultado.getDetalles()).hasSize(1);
        assertThat(producto.getStock()).isEqualByComparingTo("7.000");
    }

    @Test
    @DisplayName("H01: el precio sale de la presentación, nunca del precio heredado")
    void cobraPrecioDeLaPresentacion() {
        // El producto vale 10.00 pero la presentación elegida vale 45.90.
        ProductoQuimico producto = producto(1, "Fungicida", "10.00", "10", "1");
        producto.getPresentaciones().get(0).setPrecio(new BigDecimal("45.90"));
        prepararGuardado(cliente, producto);

        PedidoRequestDto request = PedidoRequestDto.builder()
                .modoEntrega("RECOJO")
                .tipoComprobante("BOLETA")
                .documentoReceptor("12345678")
                .items(List.of(item(1, 2)))
                .build();

        var resultado = pedidoService.registrar(request);

        assertThat(resultado.getDetalles().get(0).getPrecioUnitario())
                .isEqualByComparingTo("45.90");
        assertThat(resultado.getSubtotal()).isEqualByComparingTo("91.80");
    }

    @Test
    @DisplayName("H01: línea sin presentaciónId se rechaza con 400")
    void rechazaLineaSinPresentacion() {
        when(usuarioRepository.findById(7)).thenReturn(Optional.of(cliente));

        PedidoRequestDto request = PedidoRequestDto.builder()
                .modoEntrega("RECOJO")
                .tipoComprobante("BOLETA")
                .documentoReceptor("12345678")
                .items(List.of(new PedidoRequestDto.ItemPedidoRequestDto(1, 2, null)))
                .build();

        assertThatThrownBy(() -> pedidoService.registrar(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("presentación")
                .extracting("motivo").isEqualTo("PRESENTACION_INVALIDA");

        verify(productoRepository, never()).findById(any());
    }

    @Test
    @DisplayName("H01: presentación de otro producto se rechaza con 400")
    void rechazaPresentacionAjena() {
        ProductoQuimico producto = producto(1, "Fungicida", "10.00", "10", "1");
        when(usuarioRepository.findById(7)).thenReturn(Optional.of(cliente));
        when(productoRepository.findByIdForUpdate(1)).thenReturn(Optional.of(producto));

        PedidoRequestDto request = PedidoRequestDto.builder()
                .modoEntrega("RECOJO")
                .tipoComprobante("BOLETA")
                .documentoReceptor("12345678")
                .items(List.of(new PedidoRequestDto.ItemPedidoRequestDto(1, 1, 999)))
                .build();

        assertThatThrownBy(() -> pedidoService.registrar(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("no está disponible")
                .extracting("motivo").isEqualTo("PRESENTACION_INVALIDA");
    }

    @Test
    @DisplayName("H19: el producto se bloquea con findByIdForUpdate y no con findById")
    void usaBloqueoDeProducto() {
        ProductoQuimico producto = producto(1, "Fungicida", "45.90", "10", "1");
        prepararGuardado(cliente, producto);

        PedidoRequestDto request = PedidoRequestDto.builder()
                .modoEntrega("RECOJO")
                .tipoComprobante("BOLETA")
                .documentoReceptor("12345678")
                .items(List.of(item(1, 1)))
                .build();

        pedidoService.registrar(request);

        verify(productoRepository, org.mockito.Mockito.atLeastOnce()).findByIdForUpdate(1);
        verify(productoRepository, never()).findById(any());
    }

    @Test
    @DisplayName("Rechaza la compra cuando no hay stock suficiente y no descuenta inventario")
    void rechazaStockInsuficiente() {
        ProductoQuimico producto = producto(2, "Insecticida", "62.50", "2", "1");

        when(usuarioRepository.findById(7)).thenReturn(Optional.of(cliente));
        when(productoRepository.findByIdForUpdate(2)).thenReturn(Optional.of(producto));

        PedidoRequestDto request = PedidoRequestDto.builder()
                .modoEntrega("RECOJO")
                .tipoComprobante("BOLETA")
                .documentoReceptor("12345678")
                .items(List.of(item(2, 5)))
                .build();

        assertThatThrownBy(() -> pedidoService.registrar(request))
                .isInstanceOf(StockInsuficienteException.class)
                .hasMessageContaining("Stock insuficiente");

        assertThat(producto.getStock()).isEqualByComparingTo("2.000");
    }

    @Test
    @DisplayName("Suma varios productos y descuenta cada stock")
    void sumaVariosItems() {
        ProductoQuimico a = producto(1, "A", "10.00", "5", "1");
        ProductoQuimico b = producto(2, "B", "20.00", "5", "1");
        prepararGuardado(cliente, a, b);

        PedidoRequestDto request = PedidoRequestDto.builder()
                .modoEntrega("RECOJO")
                .tipoComprobante("BOLETA")
                .documentoReceptor("12345678")
                .items(List.of(item(1, 2), item(2, 1)))
                .build();

        var resultado = pedidoService.registrar(request);

        assertThat(resultado.getSubtotal()).isEqualByComparingTo("40.00");
        assertThat(resultado.getIgv()).isEqualByComparingTo("7.20");
        assertThat(resultado.getTotal()).isEqualByComparingTo("47.20");
        assertThat(a.getStock()).isEqualByComparingTo("3.000");
        assertThat(b.getStock()).isEqualByComparingTo("4.000");
    }

    @Test
    @DisplayName("Presentación de 25 kg: 2 sacos descuentan 50 kg, no 2 kg")
    void descuentaPresentacionesEnUnidadBase() {
        ProductoQuimico producto = producto(4, "Nitrato de potasio", "120.00", "100", "25");
        prepararGuardado(cliente, producto);

        PedidoRequestDto request = PedidoRequestDto.builder()
                .modoEntrega("RECOJO")
                .tipoComprobante("BOLETA")
                .documentoReceptor("12345678")
                .items(List.of(item(4, 2)))
                .build();

        var resultado = pedidoService.registrar(request);

        assertThat(producto.getStock()).isEqualByComparingTo("50.000");
        assertThat(resultado.getDetalles().get(0).getUnidadesPorPresentacion())
                .isEqualByComparingTo("25.000");
        assertThat(resultado.getDetalles().get(0).getCantidadUnidadBase())
                .isEqualByComparingTo("50.000");
    }

    @Test
    @DisplayName("Stock decimal: 2.5 L de un producto a granel es válido")
    void admiteStockDecimal() {
        ProductoQuimico producto = producto(6, "Boro foliar", "38.50", "10.500", "1");
        prepararGuardado(cliente, producto);

        PedidoRequestDto request = PedidoRequestDto.builder()
                .modoEntrega("RECOJO")
                .tipoComprobante("BOLETA")
                .documentoReceptor("12345678")
                .items(List.of(item(6, 3)))
                .build();

        pedidoService.registrar(request);

        assertThat(producto.getStock()).isEqualByComparingTo("7.500");
    }

    @Test
    @DisplayName("H08: el detalle del pedido usa una consulta sin doble bolsa y mapea pagos")
    void obtenerPedidoMaPpeaPagosSinDobleBolsa() {
        Pedido pedido = Pedido.builder()
                .id(5)
                .cliente(cliente)
                .estadoPedido("PENDIENTE")
                .subtotal(new BigDecimal("10.00"))
                .igv(new BigDecimal("1.80"))
                .total(new BigDecimal("11.80"))
                .detalles(new ArrayList<>())
                .pagos(new ArrayList<>())
                .build();

        when(pedidoRepository.findByIdConDetalles(5)).thenReturn(Optional.of(pedido));

        var dto = pedidoService.obtenerPorId(5);

        assertThat(dto.getId()).isEqualTo(5);
        assertThat(dto.getDetalles()).isEmpty();
        assertThat(dto.getPago()).isNull();
    }

    /** Línea con la presentación por defecto del producto de prueba. */
    private PedidoRequestDto.ItemPedidoRequestDto item(int productoId, int cantidad) {
        return new PedidoRequestDto.ItemPedidoRequestDto(productoId, cantidad,
                presentacionDe(productoId));
    }

    private static int presentacionDe(int productoId) {
        return productoId * 100 + 1;
    }

    private ProductoQuimico producto(int id, String nombre, String precio, String stock, String factor) {
        ProductoQuimico producto = ProductoQuimico.builder()
                .id(id)
                .nombre(nombre)
                .precio(new BigDecimal(precio))
                .stock(new BigDecimal(stock))
                .unidadesPorPresentacion(new BigDecimal(factor))
                .unidadMedida("KG")
                .activo(true)
                .presentaciones(new ArrayList<>())
                .build();

        producto.getPresentaciones().add(ProductoPresentacion.builder()
                .id(presentacionDe(id))
                .producto(producto)
                .nombre("Presentación " + factor)
                .factorBase(new BigDecimal(factor))
                .precio(new BigDecimal(precio))
                .activo(true)
                .build());

        return producto;
    }

    private void prepararGuardado(Usuario cliente, ProductoQuimico... productos) {
        when(usuarioRepository.findById(7)).thenReturn(Optional.of(cliente));
        for (ProductoQuimico p : productos) {
            when(productoRepository.findByIdForUpdate(p.getId())).thenReturn(Optional.of(p));
        }
        when(pedidoRepository.save(any(Pedido.class))).thenAnswer(inv -> inv.getArgument(0));
    }
}
