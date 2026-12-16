package com.diego.ordonez.linewatch.coordinacion;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.diego.ordonez.linewatch.modelo.HistorialEstacion;

class AcumuladorEstacionTest {

    @Test
    void comprobarCalculoWelford() {

        AcumuladorEstacion acumulador =
                new AcumuladorEstacion("CORTE");

        acumulador.registrar(18.0, false);
        acumulador.registrar(20.0, false);
        acumulador.registrar(22.0, true);

        HistorialEstacion historial =
                acumulador.obtenerHistorial();

        assertEquals(3, historial.numMediciones());

        assertEquals(
                20.0,
                historial.mediaAcumulada(),
                0.000001
        );

        assertEquals(
                Math.sqrt(8.0 / 3.0),
                historial.desviacionAcumulada(),
                0.000001
        );

        assertEquals(1, historial.totalDefectos());
    }
}