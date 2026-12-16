package com.diego.ordonez.linewatch;

import java.util.ArrayList;
import java.util.List;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import com.diego.ordonez.linewatch.calidad.ServicioNotificaciones;
import com.diego.ordonez.linewatch.carga.CargadorEstaciones;
import com.diego.ordonez.linewatch.coordinacion.CoordinadorLinea;
import com.diego.ordonez.linewatch.coordinacion.SincronizadorArranque;
import com.diego.ordonez.linewatch.coordinacion.SupervisorTurno;
import com.diego.ordonez.linewatch.estaciones.EstacionTrabajo;
import com.diego.ordonez.linewatch.modelo.ConfiguracionEstacion;

@SpringBootApplication
public class LineWatchApplication {

    public static void main(String[] args) {
        SpringApplication.run(LineWatchApplication.class, args);
    }

    @Bean
    CommandLineRunner ejecutarTurno(
            CargadorEstaciones cargador,
            SincronizadorArranque sincronizador,
            CoordinadorLinea coordinador,
            SupervisorTurno supervisor,
            ServicioNotificaciones servicioNotificaciones,
            @Qualifier("executorEstaciones") ExecutorService executor,
            @Value("${linewatch.rondas}") int totalRondas,
            @Value("${linewatch.probabilidad-parada}")
            double probabilidadParada,
            @Value("${linewatch.mantenimiento-min}")
            int mantenimientoMin,
            @Value("${linewatch.mantenimiento-max}")
            int mantenimientoMax) {

        return args -> {

            List<ConfiguracionEstacion> estaciones =
                    cargador.cargarEstaciones();

            List<Future<?>> tareas = new ArrayList<>();

            sincronizador.inicializar(estaciones.size());

            List<String> nombres = estaciones.stream()
                    .map(ConfiguracionEstacion::nombre)
                    .toList();

            coordinador.registrarEstaciones(nombres);

            boolean turnoCorrecto = false;

            try {

                for (ConfiguracionEstacion configuracion : estaciones) {

                    Future<?> tarea = executor.submit(
                            new EstacionTrabajo(
                                    configuracion,
                                    sincronizador,
                                    coordinador,
                                    totalRondas,
                                    probabilidadParada,
                                    mantenimientoMin,
                                    mantenimientoMax,
                                    servicioNotificaciones,
                                    supervisor
                            )
                    );

                    tareas.add(tarea);
                }

                sincronizador.esperarTodasPreparadas();

                supervisor.comprobarFallo();

                System.out.println(
                        "Todas las estaciones preparadas"
                );

                sincronizador.autorizarInicio();

                coordinador.iniciarPrimeraRonda();

                for (int ronda = 1; ronda <= totalRondas; ronda++) {

                    supervisor.comprobarFallo();

                    try {

                        coordinador.esperarMediciones();

                    } catch (IllegalStateException e) {

                        supervisor.comprobarFallo();

                        throw e;
                    }

                    supervisor.comprobarFallo(); 

                    coordinador.consolidarRonda(ronda);

                    if (ronda < totalRondas) {

                        coordinador.procesarMantenimiento(
                                ronda,
                                totalRondas
                        );

                        coordinador.autorizarRonda(ronda + 1);
                    }
                }

                for (Future<?> tarea : tareas) {
                    tarea.get();
                }

                supervisor.comprobarFallo();

                turnoCorrecto = true;

                System.out.println(
                        "Turno finalizado correctamente"
                );

                System.out.println(
                        "===== RESUMEN DE NOTIFICACIONES ====="
                );

                System.out.println(
                        "Entregadas: "
                        + servicioNotificaciones.obtenerEntregadas()
                );

                System.out.println(
                        "No entregadas: "
                        + servicioNotificaciones.obtenerNoEntregadas()
                );

                System.out.println(
                        "Total: "
                        + servicioNotificaciones.obtenerHistorial().size()
                );

                System.out.println(
                        "===== HISTORICO ACUMULADO ====="
                );

                for (ConfiguracionEstacion configuracion : estaciones) {

                    var historial =
                            coordinador.obtenerHistorialEstacion(
                                    configuracion.nombre()
                            );

                    System.out.printf(
                            "%s | Mediciones: %d | Media: %.2f | Desviacion: %.2f | Defectos: %d%n",
                            historial.estacion(),
                            historial.numMediciones(),
                            historial.mediaAcumulada(),
                            historial.desviacionAcumulada(),
                            historial.totalDefectos()
                    );
                }

            } finally {

                sincronizador.cancelarArranque();

                coordinador.finalizarCoordinacion();

                if (turnoCorrecto) {

                    System.out.println(
                            "Cerrando ExecutorService normalmente"
                    );

                    executor.shutdown();

                } else {

                    System.err.println(
                            "Turno cancelado por fallo"
                    );

                    System.err.println(
                            "Interrumpiendo tareas pendientes"
                    );

                    for (Future<?> tarea : tareas) {

                        if (!tarea.isDone()) {
                            tarea.cancel(true);
                        }
                    }

                    executor.shutdownNow();
                }

                try {

                    if (!executor.awaitTermination(
                            10,
                            TimeUnit.SECONDS)) {

                        System.err.println(
                                "Tiempo de cierre agotado"
                        );

                        executor.shutdownNow();

                        if (!executor.awaitTermination(
                                5,
                                TimeUnit.SECONDS)) {

                            System.err.println(
                                    "Advertencia: algunas tareas siguen activas"
                            );
                        }
                    }

                } catch (InterruptedException e) {

                    executor.shutdownNow();

                    Thread.currentThread().interrupt();

                    System.err.println(
                            "Hilo principal interrumpido durante el cierre"
                    );
                }

                if (executor.isTerminated()) {

                    System.out.println(
                            "ExecutorService finalizado correctamente"
                    );

                } else {

                    System.err.println(
                            "ADVERTENCIA: ExecutorService no finalizado"
                    );
                }
            }

        };
    }
}