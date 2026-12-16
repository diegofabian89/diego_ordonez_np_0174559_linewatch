package com.diego.ordonez.linewatch.carga;

import com.diego.ordonez.linewatch.modelo.ConfiguracionEstacion;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Component
public class CargadorEstaciones {

    private final String nombreArchivo;

    // Inyeccion de dependencias mediante Spring Boot
    public CargadorEstaciones(
            @Value("${linewatch.estaciones-archivo}")
            String nombreArchivo) {

        this.nombreArchivo = nombreArchivo;
    }

    // Lee y valida las estaciones del CSV
    public List<ConfiguracionEstacion> cargarEstaciones() {

        List<ConfiguracionEstacion> estaciones =
                new ArrayList<>();

        Set<String> nombres = new HashSet<>();

        ClassPathResource recurso =
                new ClassPathResource(nombreArchivo);

        try (BufferedReader lector = new BufferedReader(
                new InputStreamReader(
                        recurso.getInputStream(),
                        StandardCharsets.UTF_8))) {

            String linea;
            int numeroLinea = 0;

            while ((linea = lector.readLine()) != null) {

                numeroLinea++;

                // Eliminar BOM al inicio del archivo
                if (numeroLinea == 1) {
                    linea = linea.replace("\uFEFF", "");
                }

                // Ignorar lineas vacias
                if (linea.isBlank()) {
                    continue;
                }

                // Validar cabecera
                if (numeroLinea == 1) {

                    String cabecera =
                            "estacion,valor_min,valor_max,umbral_sigma";

                    if (!linea.trim().equals(cabecera)) {
                        throw new IllegalArgumentException(
                                "Cabecera CSV incorrecta"
                        );
                    }

                    continue;
                }

                // Separar los campos
                String[] campos = linea.split(",", -1);

                if (campos.length != 4) {
                    throw new IllegalArgumentException(
                            "Numero incorrecto de columnas en linea "
                                    + numeroLinea
                    );
                }

                try {

                    String nombre = campos[0].trim();

                    double minimo =
                            Double.parseDouble(campos[1].trim());

                    double maximo =
                            Double.parseDouble(campos[2].trim());

                    double sigma =
                            Double.parseDouble(campos[3].trim());

                    ConfiguracionEstacion estacion =
                            new ConfiguracionEstacion(
                                    nombre,
                                    minimo,
                                    maximo,
                                    sigma
                            );

                    // Comprobar estaciones duplicadas
                    if (!nombres.add(nombre)) {
                        throw new IllegalArgumentException(
                                "Estacion duplicada: " + nombre
                        );
                    }

                    estaciones.add(estacion);

                } catch (NumberFormatException e) {

                    throw new IllegalArgumentException(
                            "Valores numericos incorrectos en linea "
                                    + numeroLinea,
                            e
                    );
                }
            }

        } catch (IOException e) {

            throw new IllegalStateException(
                    "Error leyendo el archivo: " + nombreArchivo,
                    e
            );
        }

        if (estaciones.isEmpty()) {
            throw new IllegalStateException(
                    "No se encontraron estaciones en el CSV"
            );
        }

        return List.copyOf(estaciones);
    }
}
