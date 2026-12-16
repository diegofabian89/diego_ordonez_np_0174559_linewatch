package com.diego.ordonez.linewatch.coordinacion;

import com.diego.ordonez.linewatch.modelo.HistorialEstacion;

public class AcumuladorEstacion {

    private final String estacion;

    private long numMediciones = 0;

    private double media = 0.0;

    private double m2 = 0.0;

    private long totalDefectos = 0;

    public AcumuladorEstacion(String estacion) {

        if (estacion == null || estacion.isBlank()) {
            throw new IllegalArgumentException(
                    "El nombre de la estacion es obligatorio"
            );
        }

        this.estacion = estacion;
    }

    public void registrar(double valor, boolean defectuosa) {

        if (!Double.isFinite(valor)) {
            throw new IllegalArgumentException(
                    "La medicion debe ser finita"
            );
        }

        numMediciones++;

        double delta = valor - media;

        media += delta / numMediciones;

        double delta2 = valor - media;

        m2 += delta * delta2;

        if (defectuosa) {
            totalDefectos++;
        }
    }

    public HistorialEstacion obtenerHistorial() {

        double desviacion = 0.0;

        if (numMediciones > 0) {

            double varianza = m2 / numMediciones;

            desviacion = Math.sqrt(
                    Math.max(0.0, varianza)
            );
        }

        return new HistorialEstacion(
                estacion,
                numMediciones,
                media,
                desviacion,
                totalDefectos
        );
    }
}