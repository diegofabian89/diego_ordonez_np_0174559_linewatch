package com.diego.ordonez.linewatch.modelo;


public record ConfiguracionEstacion(
        String nombre,
        double valorMin,
        double valorMax,
        double umbralSigma
) {

    public ConfiguracionEstacion {

        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException(
                    "El nombre de la estacion no puede estar vacio"
            );
        }

        if (!Double.isFinite(valorMin)
                || !Double.isFinite(valorMax)
                || valorMin >= valorMax) {

            throw new IllegalArgumentException(
                    "El rango de valores no es valido"
            );
        }

        if (!Double.isFinite(umbralSigma)
                || umbralSigma <= 0) {

            throw new IllegalArgumentException(
                    "El umbral sigma debe ser mayor que cero"
            );
        }
    }
}