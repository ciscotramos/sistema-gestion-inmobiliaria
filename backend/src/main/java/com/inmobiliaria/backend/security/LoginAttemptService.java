package com.inmobiliaria.backend.security;

import com.inmobiliaria.backend.exception.TooManyLoginAttemptsException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Protección contra fuerza bruta en el inicio de sesión (OWASP A07).
 *
 * Cuenta los intentos fallidos por cuenta (correo) dentro de una ventana de 15 minutos.
 * Al llegar a 5 fallos, rechaza nuevos intentos para esa cuenta con HTTP 429 hasta que
 * la ventana termina. Un inicio de sesión correcto reinicia el contador.
 *
 * No se limita por IP porque, detrás del balanceador de Render, todas las peticiones
 * llegan con la IP del proxy y un límite por IP bloquearía a todos los usuarios a la vez.
 * Los contadores viven en memoria: se reinician con la aplicación y no se comparten
 * entre varias instancias del backend.
 */
@Service
public class LoginAttemptService {

    public static final int MAX_FALLOS_POR_CUENTA = 5;
    public static final Duration VENTANA = Duration.ofMinutes(15);
    private static final int TAMANO_MAXIMO_MAPA = 10_000;

    private static final class Registro {
        private int fallos;
        private Instant inicioVentana;
    }

    private final Clock clock;
    private final Map<String, Registro> registros = new ConcurrentHashMap<>();

    @Autowired
    public LoginAttemptService() {
        this(Clock.systemUTC());
    }

    public LoginAttemptService(Clock clock) {
        this.clock = clock;
    }

    /** Lanza TooManyLoginAttemptsException si la cuenta está bloqueada temporalmente. */
    public void verificarBloqueo(String email) {
        long restante = segundosRestantes(clave(email));
        if (restante > 0) {
            throw new TooManyLoginAttemptsException(restante);
        }
    }

    public void registrarFallo(String email) {
        limpiarVencidos();
        Instant ahora = clock.instant();
        registros.compute(clave(email), (k, actual) -> {
            if (actual == null || !ahora.isBefore(actual.inicioVentana.plus(VENTANA))) {
                actual = new Registro();
                actual.inicioVentana = ahora;
            }
            actual.fallos++;
            return actual;
        });
    }

    public void registrarExito(String email) {
        registros.remove(clave(email));
    }

    private long segundosRestantes(String clave) {
        Registro registro = registros.get(clave);
        if (registro == null || registro.fallos < MAX_FALLOS_POR_CUENTA) {
            return 0;
        }
        Instant fin = registro.inicioVentana.plus(VENTANA);
        return Math.max(Duration.between(clock.instant(), fin).getSeconds(), 0);
    }

    private void limpiarVencidos() {
        if (registros.size() < TAMANO_MAXIMO_MAPA) {
            return;
        }
        Instant ahora = clock.instant();
        registros.entrySet().removeIf(e -> !ahora.isBefore(e.getValue().inicioVentana.plus(VENTANA)));
    }

    private static String clave(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }
}
