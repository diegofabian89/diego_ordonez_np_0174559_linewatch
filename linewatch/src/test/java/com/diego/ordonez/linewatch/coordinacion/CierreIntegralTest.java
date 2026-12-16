package com.diego.ordonez.linewatch.coordinacion;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

class CierreIntegralTest {

    @Test
    void comprobarCierreIntegralAnteFallo() throws Exception {

        CoordinadorLinea coordinador = new CoordinadorLinea();

        SincronizadorArranque sincronizador =
                new SincronizadorArranque();

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        CountDownLatch tareaEsperando = new CountDownLatch(1);

        coordinador.registrarEstaciones(
                List.of("CORTE", "PINTURA")
        );

        sincronizador.inicializar(2);

        Future<?> tareaBloqueada = null;
        Future<?> tareaFallida = null;

        try {

            tareaBloqueada = executor.submit(() -> {

                try {

                    tareaEsperando.countDown();

                    coordinador.estacionTerminaMedicion(
                            "CORTE",
                            1
                    );

                } catch (InterruptedException e) {

                    Thread.currentThread().interrupt();

                } catch (IllegalStateException e) {

                    if (!coordinador.estaFinalizado()) {
                        throw e;
                    }
                }
            });

            assertTrue(
                    tareaEsperando.await(
                            3,
                            TimeUnit.SECONDS
                    )
            );

            tareaFallida = executor.submit(() -> {

                throw new IllegalStateException(
                        "Fallo simulado en PINTURA"
                );
            });

            Future<?> fallo = tareaFallida;

            ExecutionException excepcion = assertThrows(
                    ExecutionException.class,
                    () -> fallo.get(3, TimeUnit.SECONDS)
            );

            assertEquals(
                    "Fallo simulado en PINTURA",
                    excepcion.getCause().getMessage()
            );

            sincronizador.cancelarArranque();

            coordinador.finalizarCoordinacion();

            tareaBloqueada.get(3, TimeUnit.SECONDS);

            assertTrue(coordinador.estaFinalizado());

            System.out.println(
                    "PRUEBA CORRECTA: fallo detectado y Phaser cancelado"
            );

        } finally {

            sincronizador.cancelarArranque();

            coordinador.finalizarCoordinacion();

            if (tareaBloqueada != null
                    && !tareaBloqueada.isDone()) {
                tareaBloqueada.cancel(true);
            }

            if (tareaFallida != null
                    && !tareaFallida.isDone()) {
                tareaFallida.cancel(true);
            }

            executor.shutdownNow();

            assertTrue(
                    executor.awaitTermination(
                            3,
                            TimeUnit.SECONDS
                    )
            );
        }

        assertTrue(executor.isTerminated());

        System.out.println(
                "PRUEBA CORRECTA: ExecutorService finalizado"
        );
    }
}
