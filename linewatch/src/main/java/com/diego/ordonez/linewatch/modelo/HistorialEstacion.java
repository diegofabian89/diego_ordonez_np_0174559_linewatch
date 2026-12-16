package com.diego.ordonez.linewatch.modelo;

public record HistorialEstacion(
        String estacion,
        long numMediciones,
        double mediaAcumulada,
        double desviacionAcumulada,
        long totalDefectos
) {

    public HistorialEstacion {

        if (estacion == null || estacion.isBlank()) {
            throw new IllegalArgumentException(
                    "El nombre de la estacion es obligatorio"
            );
        }

        if (numMediciones < 0) {
            throw new IllegalArgumentException(
                    "El numero de mediciones no puede ser negativo"
            );
        }

        if (totalDefectos < 0 || totalDefectos > numMediciones) {
            throw new IllegalArgumentException(
                    "El numero de defectos no es valido"
            );
        }

        if (!Double.isFinite(mediaAcumulada)
                || !Double.isFinite(desviacionAcumulada)
                || desviacionAcumulada < 0) {

            throw new IllegalArgumentException(
                    "Las estadisticas acumuladas no son validas"
            );
        }
    }
}