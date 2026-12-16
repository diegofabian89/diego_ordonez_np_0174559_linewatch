package com.diego.ordonez.linewatch.modelo;

/**
 * Representa el resultado de una notificacion
 * enviada al sistema central de calidad.
 */
public record Notificacion(
        int numeroRonda,
        String estacion,
        boolean entregada
) {

    public Notificacion {

        if (numeroRonda <= 0) {
            throw new IllegalArgumentException(
                    "El numero de ronda debe ser positivo"
            );
        }

        if (estacion == null || estacion.isBlank()) {
            throw new IllegalArgumentException(
                    "El nombre de la estacion es obligatorio"
            );
        }
    }
}