package com.inmobiliaria.backend.security;

import com.inmobiliaria.backend.exception.TooManyLoginAttemptsException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

class LoginAttemptServiceUnitTest {

    /** Reloj manipulable para simular el paso del tiempo sin esperar. */
    private static final class RelojFijo extends Clock {
        private Instant ahora = Instant.parse("2026-12-04T12:00:00Z");
        void avanzar(Duration d) { ahora = ahora.plus(d); }
        @Override public ZoneOffset getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(java.time.ZoneId zone) { return this; }
        @Override public Instant instant() { return ahora; }
    }

    private static final String EMAIL = "agente@inmobiliaria.com";

    @Test
    @DisplayName("Permite intentos mientras no se alcance el máximo de fallos")
    void permiteAntesDelMaximo() {
        LoginAttemptService s = new LoginAttemptService(new RelojFijo());
        for (int i = 0; i < LoginAttemptService.MAX_FALLOS_POR_CUENTA - 1; i++) {
            s.registrarFallo(EMAIL);
        }
        assertDoesNotThrow(() -> s.verificarBloqueo(EMAIL));
    }

    @Test
    @DisplayName("Bloquea la cuenta al llegar al máximo e informa los segundos restantes")
    void bloqueaAlLlegarAlMaximo() {
        RelojFijo reloj = new RelojFijo();
        LoginAttemptService s = new LoginAttemptService(reloj);
        for (int i = 0; i < LoginAttemptService.MAX_FALLOS_POR_CUENTA; i++) {
            s.registrarFallo(EMAIL);
        }
        reloj.avanzar(Duration.ofMinutes(5));
        TooManyLoginAttemptsException ex =
                assertThrows(TooManyLoginAttemptsException.class, () -> s.verificarBloqueo(EMAIL));
        assertEquals(Duration.ofMinutes(10).getSeconds(), ex.getRetryAfterSeconds());
    }

    @Test
    @DisplayName("El bloqueo termina al vencer la ventana de 15 minutos")
    void desbloqueaAlVencerLaVentana() {
        RelojFijo reloj = new RelojFijo();
        LoginAttemptService s = new LoginAttemptService(reloj);
        for (int i = 0; i < LoginAttemptService.MAX_FALLOS_POR_CUENTA; i++) {
            s.registrarFallo(EMAIL);
        }
        reloj.avanzar(LoginAttemptService.VENTANA);
        assertDoesNotThrow(() -> s.verificarBloqueo(EMAIL));
    }

    @Test
    @DisplayName("Un inicio de sesión correcto reinicia el contador de la cuenta")
    void exitoReiniciaContador() {
        LoginAttemptService s = new LoginAttemptService(new RelojFijo());
        for (int i = 0; i < LoginAttemptService.MAX_FALLOS_POR_CUENTA - 1; i++) {
            s.registrarFallo(EMAIL);
        }
        s.registrarExito(EMAIL);
        s.registrarFallo(EMAIL);
        assertDoesNotThrow(() -> s.verificarBloqueo(EMAIL));
    }

    @Test
    @DisplayName("El correo se normaliza: mayúsculas y espacios cuentan como la misma cuenta")
    void normalizaCorreo() {
        LoginAttemptService s = new LoginAttemptService(new RelojFijo());
        for (int i = 0; i < LoginAttemptService.MAX_FALLOS_POR_CUENTA; i++) {
            s.registrarFallo(i % 2 == 0 ? "  AGENTE@Inmobiliaria.com " : EMAIL);
        }
        assertThrows(TooManyLoginAttemptsException.class, () -> s.verificarBloqueo(EMAIL));
    }

    @Test
    @DisplayName("El bloqueo de una cuenta no afecta a otras cuentas")
    void noAfectaOtrasCuentas() {
        LoginAttemptService s = new LoginAttemptService(new RelojFijo());
        for (int i = 0; i < LoginAttemptService.MAX_FALLOS_POR_CUENTA; i++) {
            s.registrarFallo(EMAIL);
        }
        assertDoesNotThrow(() -> s.verificarBloqueo("admin@inmobiliaria.com"));
    }
}
