package com.diego.ordonez.linewatch.estaciones;

public record DecisionMantenimiento(
        String estacion,
        int ronda,
        int duracion
) {

    public DecisionMantenimiento {

        if (estacion == null || estacion.isBlank()) {
            throw new IllegalArgumentException(
                    "El nombre de la estacion es obligatorio"
            );
        }

        if (ronda <= 0) {
            throw new IllegalArgumentException(
                    "La ronda debe ser positiva"
            );
        }

        if (duracion <= 0) {
            throw new IllegalArgumentException(
                    "La duracion debe ser positiva"
            );
        }
    }
}