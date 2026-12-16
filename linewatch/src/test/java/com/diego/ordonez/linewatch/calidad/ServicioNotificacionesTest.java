package com.diego.ordonez.linewatch.calidad;


import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.diego.ordonez.linewatch.modelo.Notificacion;

class ServicioNotificacionesTest {

    @Test
    void comprobarSaturacionSemaphore() throws Exception {

        ServicioNotificaciones servicio =
                new ServicioNotificaciones(
                        1,
                        10,
                        500
                );

        int numeroIntentos = 5;

        ExecutorService executor =
                Executors.newFixedThreadPool(numeroIntentos);

        CountDownLatch preparados =
                new CountDownLatch(numeroIntentos);

        CountDownLatch inicio =
                new CountDownLatch(1);

        List<Future<Notificacion>> resultados =
                new ArrayList<>();

        try {

            for (int i = 0; i < numeroIntentos; i++) {

                final int identificador = i;

                Future<Notificacion> futuro =
                        executor.submit(() -> {

                            preparados.countDown();

                            inicio.await();

                            return servicio.notificar(
                                    1,
                                    "ESTACION_" + identificador
                            );
                        });

                resultados.add(futuro);
            }

            assertTrue(
                    preparados.await(5, TimeUnit.SECONDS),
                    "Las tareas no se prepararon"
            );

            inicio.countDown();

            int entregadas = 0;
            int noEntregadas = 0;

            for (Future<Notificacion> futuro : resultados) {

                Notificacion notificacion =
                        futuro.get(5, TimeUnit.SECONDS);

                if (notificacion.entregada()) {
                    entregadas++;
                } else {
                    noEntregadas++;
                }
            }

            assertEquals(1, entregadas);

            assertEquals(4, noEntregadas);

            assertEquals(
                    entregadas,
                    servicio.obtenerEntregadas()
            );

            assertEquals(
                    noEntregadas,
                    servicio.obtenerNoEntregadas()
            );

            assertEquals(
                    numeroIntentos,
                    servicio.obtenerHistorial().size()
            );

            assertEquals(
                    1,
                    servicio.obtenerPermisosDisponibles()
            );

        } finally {

            inicio.countDown();

            executor.shutdownNow();

            assertTrue(
                    executor.awaitTermination(
                            5,
                            TimeUnit.SECONDS
                    )
            );
        }
    }
    @Test
    void comprobarLiberacionPermisoTrasInterrupcion() throws Exception {

        ServicioNotificaciones servicio =
                new ServicioNotificaciones(
                        1,
                        100,
                        5000
                );

        ExecutorService executor =
                Executors.newSingleThreadExecutor();

        CountDownLatch tareaIniciada = new CountDownLatch(1);

        try {

            Future<?> tarea = executor.submit(() -> {

                tareaIniciada.countDown();

                try {

                    servicio.notificar(
                            1,
                            "CORTE"
                    );

                } catch (InterruptedException e) {

                    Thread.currentThread().interrupt();
                }
            });

            assertTrue(
                    tareaIniciada.await(
                            3,
                            TimeUnit.SECONDS
                    )
            );

            long limite = System.nanoTime()
                    + TimeUnit.SECONDS.toNanos(3);

            while (servicio.obtenerPermisosDisponibles() != 0
                    && System.nanoTime() < limite) {

                TimeUnit.MILLISECONDS.sleep(10);
            }

            assertEquals(
                    0,
                    servicio.obtenerPermisosDisponibles(),
                    "La tarea no adquirio el permiso"
            );

            assertTrue(
                    tarea.cancel(true),
                    "No se pudo solicitar la interrupcion"
            );

            executor.shutdown();

            assertTrue(
                    executor.awaitTermination(
                            3,
                            TimeUnit.SECONDS
                    ),
                    "El hilo no finalizo"
            );

            assertEquals(
                    1,
                    servicio.obtenerPermisosDisponibles(),
                    "El Semaphore no libero su permiso"
            );
            assertEquals(
                    0,
                    servicio.obtenerEntregadas()
            );

            assertEquals(
                    1,
                    servicio.obtenerNoEntregadas()
            );

            assertEquals(
                    1,
                    servicio.obtenerHistorial().size()
            );

            assertEquals(
                    false,
                    servicio.obtenerHistorial().get(0).entregada()
            );

        } finally {

            executor.shutdownNow();

            executor.awaitTermination(
                    3,
                    TimeUnit.SECONDS
            );
        }
    }
}
