package com.diego.ordonez.linewatch.coordinacion;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.CountDownLatch;

import org.junit.jupiter.api.Test;

class FinalizacionControladaTest {

    @Test
    void comprobarCancelacionPhaser() throws Exception {

        CoordinadorLinea coordinador =
                new CoordinadorLinea();

        coordinador.registrarEstaciones(
                List.of("CORTE")
        );

        ExecutorService executor =
                Executors.newSingleThreadExecutor();

        try {

            Future<?> tarea = executor.submit(() -> {

                try {

                    coordinador.estacionTerminaMedicion(
                            "CORTE",
                            1
                    );

                } catch (InterruptedException e) {

                    Thread.currentThread().interrupt();
                } catch (IllegalStateException e) {

                    // Cancelacion esperada
                }
            });

            TimeUnit.MILLISECONDS.sleep(200);

            coordinador.finalizarCoordinacion();

            tarea.get(3, TimeUnit.SECONDS);

            assertTrue(coordinador.estaFinalizado());

        } finally {

            coordinador.finalizarCoordinacion();

            executor.shutdownNow();

            executor.awaitTermination(
                    3,
                    TimeUnit.SECONDS
            );
        }
    }
    @Test
    void comprobarInterrupcionReal() throws Exception {

        CoordinadorLinea coordinador =
                new CoordinadorLinea();

        coordinador.registrarEstaciones(
                List.of("CORTE")
        );

        ExecutorService executor =
                Executors.newSingleThreadExecutor();

        CountDownLatch tareaIniciada =
                new CountDownLatch(1);

        try {

            Future<?> tarea = executor.submit(() -> {

                tareaIniciada.countDown();

                try {

                    coordinador.estacionTerminaMedicion(
                            "CORTE",
                            1
                    );

                } catch (InterruptedException e) {

                    Thread.currentThread().interrupt();

                    coordinador.finalizarCoordinacion();

                }
            });

            assertTrue(
                    tareaIniciada.await(
                            3,
                            TimeUnit.SECONDS
                    )
            );

            boolean cancelada = tarea.cancel(true);
            
            long limite = System.nanoTime()
                    + TimeUnit.SECONDS.toNanos(3);

            while (coordinador.obtenerParticipantesPendientes() != 1
                    && System.nanoTime() < limite) {

                TimeUnit.MILLISECONDS.sleep(10);
            }

            assertEquals(
                    1,
                    coordinador.obtenerParticipantesPendientes()
            );

            assertTrue(cancelada);

            executor.shutdown();

            assertTrue(
                    executor.awaitTermination(
                            3,
                            TimeUnit.SECONDS
                    )
            );

            assertTrue(
                    coordinador.estaFinalizado()
            );

        } finally {

            coordinador.finalizarCoordinacion();

            executor.shutdownNow();

            executor.awaitTermination(
                    3,
                    TimeUnit.SECONDS
            );
        }
    }
}