package com.mango.agricultura.service.impl;

import com.mango.agricultura.dto.ProductoQuimicoDto;
import com.mango.agricultura.dto.ProductoRequestDto;
import com.mango.agricultura.mapper.ProductoMapper;
import com.mango.agricultura.model.EtapaFenologica;
import com.mango.agricultura.model.ProductoQuimico;
import com.mango.agricultura.repository.EtapaFenologicaRepository;
import com.mango.agricultura.repository.PlagaEnfermedadRepository;
import com.mango.agricultura.repository.ProductoQuimicoRepository;
import com.mango.agricultura.service.DominioAgronomico;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Presentación de insumos: inferencia de tamaño/empaque, persistencia explícita
 * y campos de la relación producto-etapa expuestos por el mapper.
 */
class ProductoPresentacionTest {

    private ProductoQuimicoRepository productoRepository;
    private EtapaFenologicaRepository etapaRepository;
    private ProductoServiceImpl servicio;

    private EtapaFenologica cuajado;

    @BeforeEach
    void setUp() {
        productoRepository = mock(ProductoQuimicoRepository.class);
        PlagaEnfermedadRepository plagaRepository = mock(PlagaEnfermedadRepository.class);
        etapaRepository = mock(EtapaFenologicaRepository.class);

        when(productoRepository.save(any(ProductoQuimico.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        cuajado = EtapaFenologica.builder().id(20).nombreEtapa("Cuajado de fruto")
                .faseFisiologica("ENERGIA_BALANCE").build();
        when(etapaRepository.findById(20)).thenReturn(Optional.of(cuajado));
        when(etapaRepository.existsById(20)).thenReturn(true);

        servicio = new ProductoServiceImpl(productoRepository, plagaRepository,
                etapaRepository, new ProductoMapper());

        // S3: las operaciones comerciales exigen rol ADMIN en el contexto.
        autenticar("ADMIN");
    }

    private void autenticar(String rol) {
        var u = com.mango.agricultura.model.Usuario.builder()
                .id(1).nombre("Test").email("t@test.com").password("x").activo(true)
                .rol(com.mango.agricultura.model.Rol.builder().id(1).nombre(rol).build())
                .build();
        var principal = new com.mango.agricultura.security.UsuarioPrincipal(u);
        org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(
                new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                        principal, null,
                        java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_" + rol))));
    }

    @org.junit.jupiter.api.AfterEach
    void limpiarSeguridad() {
        org.springframework.security.core.context.SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("DominioAgronomico infiere tamaño y empaque desde la presentación comercial")
    void infierePresentacion() {
        assertThat(DominioAgronomico.inferirTamanioPresentacion("Saco 25 kg")).isEqualTo("25 kg");
        assertThat(DominioAgronomico.inferirPresentacionPrincipal("Saco 25 kg")).isEqualTo("Bolsa");
        assertThat(DominioAgronomico.inferirTamanioPresentacion("Bidón 1 L")).isEqualTo("1 L");
        assertThat(DominioAgronomico.inferirPresentacionPrincipal("Bidón 1 L")).isEqualTo("Bidón");
        assertThat(DominioAgronomico.inferirTamanioPresentacion(null)).isNull();
        assertThat(DominioAgronomico.inferirPresentacionPrincipal("Granel")).isNull();
    }

    @Test
    @DisplayName("Crear producto infiere presentacion y completa etapasIds/Nombres")
    void crearInfierPresentacion() {
        ProductoQuimicoDto dto = servicio.crear(request("Saco 25 kg", null, null, List.of(20)));

        assertThat(dto.getTamanioPresentacion()).isEqualTo("25 kg");
        assertThat(dto.getPresentacionPrincipal()).isEqualTo("Bolsa");
        assertThat(dto.getEtapasIds()).containsExactly(20);
        assertThat(dto.getEtapasNombres()).containsExactly("Cuajado de fruto");
    }

    @Test
    @DisplayName("Valores explícitos del request tienen prioridad sobre la inferencia")
    void valoresExplicitosGanan() {
        ProductoQuimicoDto dto = servicio.crear(request("Saco 50 kg", "50 kg", "Saco", List.of(20)));

        assertThat(dto.getTamanioPresentacion()).isEqualTo("50 kg");
        assertThat(dto.getPresentacionPrincipal()).isEqualTo("Saco");
    }

    @Test
    @DisplayName("PUT sin campos de presentación conserva los almacenados")
    void actualizarConservaPresentacion() {
        ProductoQuimico existente = ProductoQuimico.builder()
                .id(5).nombre("Mancozeb 80 WP").tipo("FUNGICIDA").categoria("FUNGICIDA")
                .unidadMedida("KG").precio(new BigDecimal("45.90")).stock(BigDecimal.TEN)
                .presentacion("Saco 25 kg").tamanioPresentacion("25 kg")
                .presentacionPrincipal("Bolsa").activo(true)
                .plagas(new ArrayList<>()).etapas(new ArrayList<>(List.of(cuajado)))
                .build();
        when(productoRepository.findById(5)).thenReturn(Optional.of(existente));

        ProductoQuimicoDto dto = servicio.actualizar(5, request("Saco 25 kg", null, null, null));

        assertThat(dto.getTamanioPresentacion()).isEqualTo("25 kg");
        assertThat(dto.getPresentacionPrincipal()).isEqualTo("Bolsa");
        assertThat(dto.getEtapasIds()).containsExactly(20);
        assertThat(dto.getEtapasNombres()).containsExactly("Cuajado de fruto");
    }

    @Test
    @DisplayName("listarPorEtapa devuelve DTOs con presentación y etapas llenas")
    void listarPorEtapaEnriquecido() {
        ProductoQuimico producto = ProductoQuimico.builder()
                .id(8).nombre("Nitrato de potasio").tipo("FERTILIZANTE").categoria("POTASICO")
                .unidadMedida("KG").precio(new BigDecimal("120.00")).stock(new BigDecimal("50"))
                .presentacion("Bolsa 25 kg").tamanioPresentacion("25 kg")
                .presentacionPrincipal("Bolsa").activo(true)
                .plagas(new ArrayList<>()).etapas(new ArrayList<>(List.of(cuajado)))
                .build();
        when(productoRepository.findByEtapaId(20)).thenReturn(List.of(producto));

        List<ProductoQuimicoDto> resultado = servicio.listarPorEtapa(20);

        assertThat(resultado).hasSize(1);
        assertThat(resultado.get(0).getTamanioPresentacion()).isEqualTo("25 kg");
        assertThat(resultado.get(0).getPresentacionPrincipal()).isEqualTo("Bolsa");
        assertThat(resultado.get(0).getEtapasIds()).containsExactly(20);
        assertThat(resultado.get(0).getEtapasNombres()).containsExactly("Cuajado de fruto");
    }

    @Test
    @DisplayName("Producto sin presentación expone los campos como null")
    void sinPresentacionExponeNull() {
        ProductoQuimicoDto dto = new ProductoMapper().toDto(ProductoQuimico.builder()
                .id(9).nombre("Producto legado").activo(true)
                .plagas(new ArrayList<>()).etapas(new ArrayList<>()).build());

        assertThat(dto.getPresentacion()).isNull();
        assertThat(dto.getTamanioPresentacion()).isNull();
        assertThat(dto.getPresentacionPrincipal()).isNull();
    }

    private ProductoRequestDto request(String presentacion, String tamanio, String empaque,
                                       List<Integer> etapasIds) {
        return ProductoRequestDto.builder()
                .nombre("Producto de prueba")
                .tipo("FERTILIZANTE")
                .categoria("POTASICO")
                .composicion("N-P-K")
                .presentacion(presentacion)
                .tamanioPresentacion(tamanio)
                .presentacionPrincipal(empaque)
                .unidadMedida("KG")
                .dosisRecomendada("2 kg/planta")
                .etapaFisiologicaIdeal("ENERGIA_BALANCE")
                .precio(new BigDecimal("45.90"))
                .stock(new BigDecimal("120"))
                .unidadesPorPresentacion(BigDecimal.ONE)
                .etapasIds(etapasIds)
                .build();
    }
}
