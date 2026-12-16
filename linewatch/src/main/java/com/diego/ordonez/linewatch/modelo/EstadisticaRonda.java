package com.diego.ordonez.linewatch.modelo;

import java.util.List;

public record EstadisticaRonda(
        int numeroRonda,
        List<MedicionRonda> medicionesDeLaRonda,
        int estacionesDefectuosas
) {

    public EstadisticaRonda {

        if (numeroRonda <= 0) {
            throw new IllegalArgumentException(
                    "El numero de ronda debe ser positivo"
            );
        }

        if (medicionesDeLaRonda == null) {
            throw new IllegalArgumentException(
                    "La lista de mediciones no puede ser nula"
            );
        }

        medicionesDeLaRonda = List.copyOf(medicionesDeLaRonda);

        if (medicionesDeLaRonda.stream()
                .anyMatch(m -> m.numeroRonda() != numeroRonda)) {

            throw new IllegalArgumentException(
                    "Las mediciones deben pertenecer a la misma ronda"
            );
        }

        long defectosCalculados = medicionesDeLaRonda.stream()
                .filter(MedicionRonda::defectuosa)
                .count();

        if (estacionesDefectuosas != defectosCalculados) {
            throw new IllegalArgumentException(
                    "El numero de estaciones defectuosas no coincide"
            );
        }
    }
}