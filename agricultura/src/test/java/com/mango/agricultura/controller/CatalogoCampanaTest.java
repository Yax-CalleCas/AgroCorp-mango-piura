package com.mango.agricultura.controller;

import com.mango.agricultura.mapper.ProductoMapper;
import com.mango.agricultura.model.EtapaFenologica;
import com.mango.agricultura.model.ProductoQuimico;
import com.mango.agricultura.model.VariedadMango;
import com.mango.agricultura.repository.EtapaFenologicaRepository;
import com.mango.agricultura.repository.PlagaEnfermedadRepository;
import com.mango.agricultura.repository.VariedadMangoRepository;
import com.mango.agricultura.service.ImagenStorageService;
import com.mango.agricultura.service.impl.CatalogoServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Contrato JSON de la campaña de mango:
 * {@code GET /api/etapas/campana-mango} y su alias
 * {@code GET /api/etapas?tipo=campana-mango}.
 */
class CatalogoCampanaTest {

    private final JsonMapper json = JsonMapper.builder().build();
    private MockMvc mockMvc;
    private VariedadMangoRepository variedadRepository;
    private EtapaFenologicaRepository etapaRepository;

    private EtapaFenologica brotacion;
    private EtapaFenologica floracion;
    private VariedadMango kent;

    @BeforeEach
    void setUp() {
        variedadRepository = mock(VariedadMangoRepository.class);
        etapaRepository = mock(EtapaFenologicaRepository.class);
        PlagaEnfermedadRepository plagaRepository = mock(PlagaEnfermedadRepository.class);

        CatalogoServiceImpl service = new CatalogoServiceImpl(
                variedadRepository, plagaRepository, etapaRepository, new ProductoMapper(),
                mock(ImagenStorageService.class));
        mockMvc = MockMvcBuilders.standaloneSetup(new CatalogoController(service)).build();

        kent = VariedadMango.builder().id(7).nombre("Kent").build();

        ProductoQuimico urea = ProductoQuimico.builder()
                .id(3).nombre("Urea agrícola 46%").activo(true).etapas(new ArrayList<>()).build();
        ProductoQuimico mancozeb = ProductoQuimico.builder()
                .id(1).nombre("Mancozeb 80 WP").activo(true).etapas(new ArrayList<>()).build();
        ProductoQuimico inactivo = ProductoQuimico.builder()
                .id(99).nombre("Retirado").activo(false).etapas(new ArrayList<>()).build();

        brotacion = EtapaFenologica.builder()
                .id(11).variedad(kent).nombreEtapa("Brotación").codigo("BROTACION")
                .faseFisiologica("ENERGIA_BALANCE").orden(1).diasDuracion(21)
                .imagenUrl("/img/etapas/brotacion.svg")
                .recomendacionesGenerales("Aplicar urea fraccionada.")
                .erroresComunes("Exceso de riego.")
                .productos(new ArrayList<>(List.of(urea, mancozeb, inactivo)))
                .build();

        // Etapa con campos nuevos sin dato: deben viajar como null explícito.
        floracion = EtapaFenologica.builder()
                .id(12).variedad(kent).nombreEtapa("Floración").faseFisiologica("ESTRES_NECESARIO")
                .orden(2).diasDuracion(15).productos(new ArrayList<>())
                .build();

        when(variedadRepository.findByNombreIgnoreCase("Kent")).thenReturn(Optional.of(kent));
        when(etapaRepository.buscarConFiltros(7, null))
                .thenReturn(List.of(brotacion, floracion,
                        etapa(13, "Cuajado de fruto", 3),
                        etapa(14, "Desarrollo de fruto", 4),
                        etapa(15, "Maduración y cosecha", 5)));
    }

    private EtapaFenologica etapa(int id, String nombre, int orden) {
        return EtapaFenologica.builder()
                .id(id).variedad(kent).nombreEtapa(nombre).faseFisiologica("ENERGIA_BALANCE")
                .orden(orden).diasDuracion(20).productos(new ArrayList<>())
                .build();
    }

    @Test
    @DisplayName("GET /api/etapas/campana-mango devuelve wrapper con 5 etapas y campos nuevos")
    void campanaMangoDevuelveWrapperConCamposNuevos() throws Exception {
        String body = mockMvc.perform(get("/api/etapas/campana-mango"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        JsonNode root = json.readTree(body);
        assertThat(root.has("etapas")).isTrue();
        assertThat(root.get("etapas").isArray()).isTrue();
        assertThat(root.get("etapas")).hasSize(5);

        JsonNode primera = root.get("etapas").get(0);
        assertThat(primera.get("nombreEtapa").asString()).isEqualTo("Brotación");
        assertThat(primera.get("imagenUrl").asString()).isEqualTo("/img/etapas/brotacion.svg");
        assertThat(primera.get("recomendacionesGenerales").asString())
                .isEqualTo("Aplicar urea fraccionada.");
        assertThat(primera.get("erroresComunes").asString()).isEqualTo("Exceso de riego.");
        assertThat(idsDe(primera.get("insumosRecomendados"))).containsExactly(1, 3);

        // Campos nulos: la clave debe existir y valer null (no omitirse).
        JsonNode segunda = root.get("etapas").get(1);
        for (String campo : List.of("imagenUrl", "recomendacionesGenerales", "erroresComunes")) {
            assertThat(segunda.has(campo)).as("campo %s presente", campo).isTrue();
            assertThat(segunda.get(campo).isNull()).as("campo %s null", campo).isTrue();
        }
        assertThat(segunda.get("insumosRecomendados").isArray()).isTrue();
        assertThat(segunda.get("insumosRecomendados")).isEmpty();
    }

    @Test
    @DisplayName("GET /api/etapas?tipo=campana-mango devuelve el mismo wrapper")
    void aliasTipoDevuelveWrapper() throws Exception {
        String body = mockMvc.perform(get("/api/etapas").param("tipo", "campana-mango"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        JsonNode root = json.readTree(body);
        assertThat(root.get("etapas")).hasSize(5);
        assertThat(root.get("etapas").get(0).has("insumosRecomendados")).isTrue();
    }

    @Test
    @DisplayName("GET /api/etapas sin tipo conserva el arreglo plano de siempre")
    void listadoSinTipoSigueSiendoArreglo() throws Exception {
        when(etapaRepository.buscarConFiltros(null, null)).thenReturn(List.of(brotacion));

        String body = mockMvc.perform(get("/api/etapas"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        JsonNode root = json.readTree(body);
        assertThat(root.isArray()).isTrue();
        assertThat(root).hasSize(1);
    }

    @Test
    @DisplayName("Sin variedad Kent la campaña cae a todas las etapas registradas")
    void sinKentCaeATodasLasEtapas() throws Exception {
        when(variedadRepository.findByNombreIgnoreCase("Kent")).thenReturn(Optional.empty());
        when(etapaRepository.buscarConFiltros(null, null)).thenReturn(List.of(brotacion, floracion));

        String body = mockMvc.perform(get("/api/etapas/campana-mango"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        JsonNode root = json.readTree(body);
        assertThat(root.get("etapas")).hasSize(2);
        verify(etapaRepository).buscarConFiltros(null, null);
    }

    private List<Integer> idsDe(JsonNode array) {
        List<Integer> ids = new ArrayList<>();
        array.forEach(nodo -> ids.add(nodo.asInt()));
        return ids;
    }
}
