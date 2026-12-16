package com.diego.ordonez.linewatch.modelo;

/**
 * Representa una medicion realizada por una estacion
 * durante una ronda de produccion.
 */
public record MedicionRonda(
        String estacion,
        int numeroRonda,
        double valor,
        boolean defectuosa
) {

    public MedicionRonda {

        if (estacion == null || estacion.isBlank()) {
            throw new IllegalArgumentException(
                    "El nombre de la estacion es obligatorio"
            );
        }

        if (numeroRonda <= 0) {
            throw new IllegalArgumentException(
                    "El numero de ronda debe ser positivo"
            );
        }

        if (!Double.isFinite(valor)) {
            throw new IllegalArgumentException(
                    "El valor de la medicion debe ser finito"
            );
        }
    }
}
