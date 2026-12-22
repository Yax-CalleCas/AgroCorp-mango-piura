package com.mango.agricultura.service.impl;

import com.mango.agricultura.dto.ProductoRequestDto;
import com.mango.agricultura.mapper.ProductoMapper;
import com.mango.agricultura.model.EtapaFenologica;
import com.mango.agricultura.model.PlagaEnfermedad;
import com.mango.agricultura.model.ProductoQuimico;
import com.mango.agricultura.repository.EtapaFenologicaRepository;
import com.mango.agricultura.repository.PlagaEnfermedadRepository;
import com.mango.agricultura.repository.ProductoQuimicoRepository;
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
 * Regresión del P0(a) y P0(b): PUT de producto con colecciones gestionadas.
 *
 * El fallo original era 500 SIEMPRE porque se asignaba List.of() (inmutable)
 * a la colección de una entidad gestionada por Hibernate.
 */
class ProductoServiceImplTest {

    private ProductoQuimicoRepository productoRepository;
    private PlagaEnfermedadRepository plagaRepository;
    private EtapaFenologicaRepository etapaRepository;
    private ProductoServiceImpl servicio;

    private PlagaEnfermedad antracnosis;
    private EtapaFenologica floracion;

    @BeforeEach
    void setUp() {
        productoRepository = mock(ProductoQuimicoRepository.class);
        plagaRepository = mock(PlagaEnfermedadRepository.class);
        etapaRepository = mock(EtapaFenologicaRepository.class);

        when(productoRepository.save(any(ProductoQuimico.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        antracnosis = PlagaEnfermedad.builder().id(1).nombre("Antracnosis").tipo("Enfermedad").build();
        floracion = EtapaFenologica.builder().id(10).nombreEtapa("Floración")
                .faseFisiologica("ESTRES_NECESARIO").build();

        when(plagaRepository.findById(1)).thenReturn(Optional.of(antracnosis));
        when(etapaRepository.findById(10)).thenReturn(Optional.of(floracion));

        servicio = new ProductoServiceImpl(productoRepository, plagaRepository,
                etapaRepository, new ProductoMapper());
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
    @DisplayName("P0(a): actualizar un producto existente no lanza y conserva la lista mutable")
    void actualizarNoRompeConListaInmutable() {
        ProductoQuimico existente = productoExistente();
        when(productoRepository.findById(1)).thenReturn(Optional.of(existente));

        var resultado = servicio.actualizar(1, request(null, null));

        assertThat(resultado).isNotNull();
        assertThat(resultado.getNombre()).isEqualTo("Mancozeb 80 WP");
        assertThat(existente.getPlagas()).isInstanceOf(ArrayList.class);
        assertThat(existente.getEtapas()).isInstanceOf(ArrayList.class);
    }

    @Test
    @DisplayName("P0(b): etapasIds null conserva las etapas existentes")
    void etapasNullNoModifica() {
        ProductoQuimico existente = productoExistente();
        existente.getEtapas().add(floracion);
        when(productoRepository.findById(1)).thenReturn(Optional.of(existente));

        var resultado = servicio.actualizar(1, request(List.of(1), null));

        assertThat(resultado.getEtapasIds()).containsExactly(10);
        assertThat(existente.getEtapas()).hasSize(1);
    }

    @Test
    @DisplayName("P0(b): etapasIds vacío borra las etapas")
    void etapasVaciasBorran() {
        ProductoQuimico existente = productoExistente();
        existente.getEtapas().add(floracion);
        when(productoRepository.findById(1)).thenReturn(Optional.of(existente));

        var resultado = servicio.actualizar(1, request(List.of(1), List.of()));

        assertThat(resultado.getEtapasIds()).isEmpty();
        assertThat(existente.getEtapas()).isEmpty();
    }

    @Test
    @DisplayName("P0(b): etapasIds con ids reemplaza la colección")
    void etapasConIdsReemplazan() {
        ProductoQuimico existente = productoExistente();
        when(productoRepository.findById(1)).thenReturn(Optional.of(existente));

        var resultado = servicio.actualizar(1, request(List.of(1), List.of(10)));

        assertThat(resultado.getEtapasIds()).containsExactly(10);
        assertThat(resultado.getPlagasIds()).containsExactly(1);
    }

    @Test
    @DisplayName("plagasIds null conserva las plagas existentes")
    void plagasNullNoModifica() {
        ProductoQuimico existente = productoExistente();
        existente.getPlagas().add(antracnosis);
        when(productoRepository.findById(1)).thenReturn(Optional.of(existente));

        var resultado = servicio.actualizar(1, request(null, List.of(10)));

        assertThat(resultado.getPlagasIds()).containsExactly(1);
    }

    @Test
    @DisplayName("plagasIds vacío borra las plagas")
    void plagasVaciasBorran() {
        ProductoQuimico existente = productoExistente();
        existente.getPlagas().add(antracnosis);
        when(productoRepository.findById(1)).thenReturn(Optional.of(existente));

        var resultado = servicio.actualizar(1, request(List.of(), List.of(10)));

        assertThat(resultado.getPlagasIds()).isEmpty();
    }

    private ProductoQuimico productoExistente() {
        return ProductoQuimico.builder()
                .id(1)
                .nombre("Mancozeb 80 WP")
                .tipo("FUNGICIDA")
                .categoria("FUNGICIDA")
                .unidadMedida("KG")
                .precio(new BigDecimal("45.90"))
                .stock(new BigDecimal("120"))
                .unidadesPorPresentacion(BigDecimal.ONE)
                .activo(true)
                .plagas(new ArrayList<>())
                .etapas(new ArrayList<>())
                .build();
    }

    private ProductoRequestDto request(List<Integer> plagasIds, List<Integer> etapasIds) {
        return ProductoRequestDto.builder()
                .nombre("Mancozeb 80 WP")
                .tipo("FUNGICIDA")
                .categoria("FUNGICIDA")
                .composicion("Mancozeb 80%")
                .presentacion("Saco 1 kg")
                .unidadMedida("KG")
                .dosisRecomendada("2.5 g/L de agua")
                .etapaFisiologicaIdeal("ENERGIA_BALANCE")
                .precio(new BigDecimal("45.90"))
                .stock(new BigDecimal("120"))
                .unidadesPorPresentacion(BigDecimal.ONE)
                .plagasIds(plagasIds)
                .etapasIds(etapasIds)
                .build();
    }
}
