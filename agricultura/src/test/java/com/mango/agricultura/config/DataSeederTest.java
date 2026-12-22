package com.mango.agricultura.config;

import com.mango.agricultura.model.Rol;
import com.mango.agricultura.model.Usuario;
import com.mango.agricultura.repository.EtapaFenologicaRepository;
import com.mango.agricultura.repository.PlagaEnfermedadRepository;
import com.mango.agricultura.repository.ProductoQuimicoRepository;
import com.mango.agricultura.repository.RolRepository;
import com.mango.agricultura.repository.UsuarioRepository;
import com.mango.agricultura.repository.VariedadMangoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Las cuentas demo ya no tienen contraseña fija: solo se crean en desarrollo
 * cuando se configura DEMO_PASSWORD.
 */
class DataSeederTest {

    private UsuarioRepository usuarioRepository;
    private RolRepository rolRepository;
    private PasswordEncoder passwordEncoder;
    private VariedadMangoRepository variedadRepository;
    private AppProperties appProperties;
    private DataSeeder seeder;

    @BeforeEach
    void setUp() {
        variedadRepository = mock(VariedadMangoRepository.class);
        usuarioRepository = mock(UsuarioRepository.class);
        rolRepository = mock(RolRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        appProperties = new AppProperties();

        when(variedadRepository.count()).thenReturn(1L);

        seeder = new DataSeeder(
                variedadRepository,
                mock(EtapaFenologicaRepository.class),
                mock(PlagaEnfermedadRepository.class),
                mock(ProductoQuimicoRepository.class),
                usuarioRepository,
                rolRepository,
                passwordEncoder,
                appProperties);
    }

    @Test
    @DisplayName("sin DEMO_PASSWORD no se crea ninguna cuenta demo")
    void sinDemoPasswordNoCreaUsuarios() {
        appProperties.getSeed().setEnabled(true);
        appProperties.getSeed().setDemoPassword("");

        seeder.run();

        verifyNoInteractions(usuarioRepository);
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    @DisplayName("con DEMO_PASSWORD válido crea las cuentas demo con esa contraseña")
    void conDemoPasswordCreaUsuarios() {
        appProperties.getSeed().setEnabled(true);
        appProperties.getSeed().setDemoPassword("ClaveSoloDev-2026!");
        Rol rol = Rol.builder().id(1).nombre("ADMIN").build();
        when(usuarioRepository.existsByEmailIgnoreCase(anyString())).thenReturn(false);
        when(rolRepository.findByNombreIgnoreCase(anyString())).thenReturn(Optional.of(rol));
        when(passwordEncoder.encode("ClaveSoloDev-2026!")).thenReturn("$2a$10$hash");

        seeder.run();

        verify(passwordEncoder, times(6)).encode("ClaveSoloDev-2026!");
        verify(usuarioRepository, times(6)).save(any(Usuario.class));
    }

    @Test
    @DisplayName("con seed desactivado (producción) no hace nada")
    void seedDesactivadoNoCreaUsuarios() {
        appProperties.getSeed().setEnabled(false);
        appProperties.getSeed().setDemoPassword("ClaveSoloDev-2026!");

        seeder.run();

        verifyNoInteractions(usuarioRepository);
        verifyNoInteractions(variedadRepository);
    }
}
