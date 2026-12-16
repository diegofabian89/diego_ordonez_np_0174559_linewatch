package com.diego.ordonez.linewatch.coordinacion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

class SincronizadorArranqueTest {

    @Test
    void comprobarCancelacionDuranteArranque() throws Exception {

        SincronizadorArranque sincronizador =
                new SincronizadorArranque();

        sincronizador.inicializar(2);

        ExecutorService executor =
                Executors.newSingleThreadExecutor();

        CountDownLatch tareaIniciada =
                new CountDownLatch(1);

        try {

            Future<Boolean> tarea = executor.submit(() -> {

                tareaIniciada.countDown();

                sincronizador.esperarAutorizacion();

                return true;
            });

            assertTrue(
                    tareaIniciada.await(3, TimeUnit.SECONDS)
            );

            sincronizador.estacionPreparada();

            sincronizador.cancelarArranque();

            ExecutionException excepcion = assertThrows(
                    ExecutionException.class,
                    () -> tarea.get(3, TimeUnit.SECONDS)
            );

            assertTrue(
                    excepcion.getCause()
                            instanceof IllegalStateException
            );

            assertEquals(
                    "El arranque fue cancelado",
                    excepcion.getCause().getMessage()
            );

            assertFalse(
                    tarea.isCancelled()
            );

            System.out.println(
                    "PRUEBA CORRECTA: arranque cancelado"
            );

        } finally {

            sincronizador.cancelarArranque();

            executor.shutdownNow();

            assertTrue(
                    executor.awaitTermination(
                            3,
                            TimeUnit.SECONDS
                    )
            );
        }
    }
    
    @Test
    void comprobarQueNoSeAutorizaArranqueCancelado() {

        SincronizadorArranque sincronizador =
                new SincronizadorArranque();

        sincronizador.inicializar(2);

        sincronizador.cancelarArranque();

        IllegalStateException excepcion = assertThrows(
                IllegalStateException.class,
                sincronizador::autorizarInicio
        );

        assertEquals(
                "No se puede autorizar un arranque cancelado",
                excepcion.getMessage()
        );

        System.out.println(
                "PRUEBA CORRECTA: arranque cancelado no autorizado"
        );
    }
    
    @Test
    void comprobarCancelacionMientrasEsperaPreparacion()
            throws Exception {

        SincronizadorArranque sincronizador =
                new SincronizadorArranque();

        sincronizador.inicializar(2);

        ExecutorService executor =
                Executors.newSingleThreadExecutor();

        CountDownLatch esperaIniciada =
                new CountDownLatch(1);

        try {

            Future<?> tarea = executor.submit(() -> {

                esperaIniciada.countDown();

                sincronizador.esperarTodasPreparadas();

                return null;
            });

            assertTrue(
                    esperaIniciada.await(
                            3,
                            TimeUnit.SECONDS
                    )
            );

            sincronizador.cancelarArranque();

            ExecutionException excepcion = assertThrows(
                    ExecutionException.class,
                    () -> tarea.get(3, TimeUnit.SECONDS)
            );

            assertTrue(
                    excepcion.getCause()
                            instanceof IllegalStateException
            );

            assertEquals(
                    "No se pudo completar la puesta a punto",
                    excepcion.getCause().getMessage()
            );

            System.out.println(
                    "PRUEBA CORRECTA: espera de preparacion cancelada"
            );

        } finally {

            sincronizador.cancelarArranque();

            executor.shutdownNow();

            assertTrue(
                    executor.awaitTermination(
                            3,
                            TimeUnit.SECONDS
                    )
            );
        }
    }
}