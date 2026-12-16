package com.diego.ordonez.linewatch.coordinacion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SupervisorTurnoTest {

    @Test
    void comprobarDeteccionAutomaticaDeFallo() {

        CoordinadorLinea coordinador =
                new CoordinadorLinea();

        SincronizadorArranque sincronizador =
                new SincronizadorArranque();

        sincronizador.inicializar(2);

        SupervisorTurno supervisor =
                new SupervisorTurno(
                        coordinador,
                        sincronizador
                );

        IllegalStateException falloOriginal =
                new IllegalStateException(
                        "Fallo simulado en PINTURA"
                );

        supervisor.registrarFallo(falloOriginal);

        IllegalStateException excepcion = assertThrows(
                IllegalStateException.class,
                supervisor::comprobarFallo
        );

        assertEquals(
                "El turno ha fallado",
                excepcion.getMessage()
        );

        assertSame(
                falloOriginal,
                excepcion.getCause()
        );

        assertTrue(
                coordinador.estaFinalizado()
        );

        System.out.println(
                "PRUEBA CORRECTA: supervisor detecta y conserva el fallo"
        );
    }
}