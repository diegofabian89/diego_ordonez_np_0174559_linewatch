package com.diego.ordonez.linewatch.coordinacion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

class IntegracionCierreAutomaticoTest {

    @Test
    void comprobarCierreAutomaticoAnteFallo() throws Exception {

        CoordinadorLinea coordinador = new CoordinadorLinea();

        SincronizadorArranque sincronizador =
                new SincronizadorArranque();

        SupervisorTurno supervisor =
                new SupervisorTurno(
                        coordinador,
                        sincronizador
                );

        sincronizador.inicializar(2);

        coordinador.registrarEstaciones(
                List.of("CORTE", "PINTURA")
        );

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        CountDownLatch tareaIniciada =
                new CountDownLatch(1);

        IllegalStateException falloOriginal =
                new IllegalStateException(
                        "Fallo simulado en PINTURA"
                );

        try {

            Future<?> tareaCorte = executor.submit(() -> {

                try {

                    tareaIniciada.countDown();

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
                    tareaIniciada.await(
                            3,
                            TimeUnit.SECONDS
                    )
            );

            Future<?> tareaPintura = executor.submit(() -> {

                supervisor.registrarFallo(falloOriginal);

                throw falloOriginal;
            });

            ExecutionException excepcion = assertThrows(
                    ExecutionException.class,
                    () -> tareaPintura.get(
                            3,
                            TimeUnit.SECONDS
                    )
            );

            assertSame(
                    falloOriginal,
                    excepcion.getCause()
            );

            tareaCorte.get(3, TimeUnit.SECONDS);

            assertTrue(coordinador.estaFinalizado());

            IllegalStateException falloTurno = assertThrows(
                    IllegalStateException.class,
                    supervisor::comprobarFallo
            );

            assertEquals(
                    "El turno ha fallado",
                    falloTurno.getMessage()
            );

            assertSame(
                    falloOriginal,
                    falloTurno.getCause()
            );

            System.out.println(
                    "PRUEBA CORRECTA: fallo detectado automaticamente"
            );

        } finally {

            sincronizador.cancelarArranque();

            coordinador.finalizarCoordinacion();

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
                "PRUEBA CORRECTA: cierre integral completado"
        );
    }
}