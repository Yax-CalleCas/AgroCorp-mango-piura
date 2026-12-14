package com.mango.agricultura.service.impl;

import com.mango.agricultura.config.ChatbotProperties;
import com.mango.agricultura.dto.ChatRequestDto;
import com.mango.agricultura.dto.ChatResponseDto;
import com.mango.agricultura.mapper.ChatMapper;
import com.mango.agricultura.model.HistorialChat;
import com.mango.agricultura.model.PlagaEnfermedad;
import com.mango.agricultura.model.ProductoQuimico;
import com.mango.agricultura.model.Usuario;
import com.mango.agricultura.repository.HistorialChatRepository;
import com.mango.agricultura.repository.PlagaEnfermedadRepository;
import com.mango.agricultura.repository.ProductoQuimicoRepository;
import com.mango.agricultura.repository.UsuarioRepository;
import com.mango.agricultura.security.SecurityUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Pruebas del matcher de la base de conocimiento del chatbot.
 * No se realiza ninguna llamada real a IA ni a base de datos.
 */
@ExtendWith(MockitoExtension.class)
class ChatbotServiceImplTest {

    @Mock
    private PlagaEnfermedadRepository plagaRepository;
    @Mock
    private ProductoQuimicoRepository productoRepository;
    @Mock
    private HistorialChatRepository historialRepository;
    @Mock
    private UsuarioRepository usuarioRepository;

    private ChatbotServiceImpl chatbotService;

    @BeforeEach
    void setUp() {
        ChatbotProperties properties = new ChatbotProperties();
        properties.getAi().setEnabled(false);

        chatbotService = new ChatbotServiceImpl(
                plagaRepository,
                productoRepository,
                historialRepository,
                usuarioRepository,
                new ChatMapper(),
                properties,
                JsonMapper.builder().build());
    }

    @Test
    @DisplayName("Detecta la plaga por nombre y responde con dosis desde BD, sin consumir tokens")
    void respondeDesdeBaseDeConocimiento() {
        PlagaEnfermedad antracnosis = PlagaEnfermedad.builder()
                .id(1)
                .nombre("Antracnosis")
                .tipo("Enfermedad")
                .sintomasDescripcion("Manchas negras en hojas y frutos")
                .build();

        ProductoQuimico mancozeb = ProductoQuimico.builder()
                .id(1)
                .nombre("Mancozeb 80WP")
                .tipo("FUNGICIDA")
                .dosisRecomendada("2.5 g/L")
                .precio(new BigDecimal("45.90"))
                .stock(new BigDecimal("10"))
                .build();

        when(plagaRepository.findAll()).thenReturn(List.of(antracnosis));
        when(productoRepository.findByPlagaId(1)).thenReturn(List.of(mancozeb));

        ChatResponseDto respuesta = chatbotService.responder(
                ChatRequestDto.builder().mensaje("Hola, tengo antracnosis en mi mango Kent").build());

        assertThat(respuesta.getFuente()).isEqualTo("BD_PREDEFINIDA");
        assertThat(respuesta.getTemaDetectado()).isEqualTo("Antracnosis");
        assertThat(respuesta.getTokensConsumidos()).isZero();
        assertThat(respuesta.getRespuesta()).contains("2.5 g/L");
        assertThat(respuesta.getProductos()).hasSize(1);
    }

    @Test
    @DisplayName("Detecta la enfermedad aunque el usuario omita las tildes")
    void detectaSinTildes() {
        PlagaEnfermedad oidio = PlagaEnfermedad.builder()
                .id(3)
                .nombre("Oídio")
                .tipo("Enfermedad")
                .build();

        when(plagaRepository.findAll()).thenReturn(List.of(oidio));
        when(productoRepository.findByPlagaId(3)).thenReturn(List.of());

        ChatResponseDto respuesta = chatbotService.responder(
                ChatRequestDto.builder().mensaje("que hago con el oidio").build());

        assertThat(respuesta.getFuente()).isEqualTo("BD_PREDEFINIDA");
        assertThat(respuesta.getTemaDetectado()).isEqualTo("Oídio");
    }

    @Test
    @DisplayName("Usa el fallback guiado cuando no hay coincidencia y la IA está deshabilitada")
    void usaFallbackGuiado() {
        PlagaEnfermedad antracnosis = PlagaEnfermedad.builder()
                .id(1).nombre("Antracnosis").tipo("Enfermedad").build();

        when(plagaRepository.findAll()).thenReturn(List.of(antracnosis));

        ChatResponseDto respuesta = chatbotService.responder(
                ChatRequestDto.builder().mensaje("Como preparo el terreno para sembrar").build());

        assertThat(respuesta.getFuente()).isEqualTo("FALLBACK_GUIADO");
        assertThat(respuesta.getTokensConsumidos()).isZero();
        assertThat(respuesta.getRespuesta()).contains("Antracnosis");
    }

    @Test
    @DisplayName("Persiste fuente, tema, confianza y cita en el historial")
    void persisteTrazabilidadEnHistorial() {
        PlagaEnfermedad antracnosis = PlagaEnfermedad.builder()
                .id(1).nombre("Antracnosis").tipo("Enfermedad").build();
        Usuario usuario = Usuario.builder().id(7).nombre("Productor").email("p@agrocorp.pe")
                .password("x").build();

        when(plagaRepository.findAll()).thenReturn(List.of(antracnosis));
        when(productoRepository.findByPlagaId(1)).thenReturn(List.of());
        when(usuarioRepository.findById(7)).thenReturn(Optional.of(usuario));

        try (MockedStatic<SecurityUtils> seguridad = Mockito.mockStatic(SecurityUtils.class)) {
            seguridad.when(SecurityUtils::getUsuarioId).thenReturn(7);
            chatbotService.responder(ChatRequestDto.builder()
                    .mensaje("Tengo antracnosis en mi mango").build());
        }

        ArgumentCaptor<HistorialChat> captor = ArgumentCaptor.forClass(HistorialChat.class);
        verify(historialRepository).save(captor.capture());
        HistorialChat guardado = captor.getValue();

        assertThat(guardado.getFuente()).isEqualTo("BD_PREDEFINIDA");
        assertThat(guardado.getTemaDetectado()).isEqualTo("Antracnosis");
        assertThat(guardado.getConfianza()).isEqualTo(1.0);
        assertThat(guardado.getCita()).isEqualTo("Base AgroCorp — Antracnosis");
    }
}
