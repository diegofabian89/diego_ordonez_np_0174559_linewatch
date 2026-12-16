package com.diego.ordonez.linewatch.coordinacion;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import org.springframework.stereotype.Component;

@Component
public class SincronizadorArranque {

    private static final long TIMEOUT_SEGUNDOS = 15;

    private CountDownLatch estacionesPreparadas;

    private CountDownLatch autorizacionInicio;

    private volatile boolean cancelado = false;
    
    private CountDownLatch cancelacion;

    public synchronized void inicializar(int numeroEstaciones) {

        if (numeroEstaciones <= 0) {
            throw new IllegalArgumentException(
                    "Debe existir al menos una estacion"
            );
        }

        estacionesPreparadas =
                new CountDownLatch(numeroEstaciones);

        autorizacionInicio =
                new CountDownLatch(1);

        cancelado = false;
        
        cancelacion = new CountDownLatch(1);
    }

    public void estacionPreparada() {

        comprobarInicializacion();

        if (!cancelado) {
            estacionesPreparadas.countDown();
        }
    }

    public void esperarTodasPreparadas()
            throws InterruptedException {

        comprobarInicializacion();

        long limite = System.nanoTime()
                + TimeUnit.SECONDS.toNanos(15);

        while (!cancelado) {

            if (estacionesPreparadas.await(
                    100,
                    TimeUnit.MILLISECONDS)) {

                if (cancelado) {
                    break;
                }

                return;
            }

            if (System.nanoTime() >= limite) {
                break;
            }
        }

        throw new IllegalStateException(
                "No se pudo completar la puesta a punto"
        );
    }

    public void esperarAutorizacion()
            throws InterruptedException {

        comprobarInicializacion();

        boolean autorizado = autorizacionInicio.await(
                TIMEOUT_SEGUNDOS,
                TimeUnit.SECONDS
        );

        if (!autorizado || cancelado) {
            throw new IllegalStateException(
                    "El arranque fue cancelado"
            );
        }
    }

    public void autorizarInicio() {

        comprobarInicializacion();

        if (cancelado) {
            throw new IllegalStateException(
                    "No se puede autorizar un arranque cancelado"
            );
        }

        autorizacionInicio.countDown();
    }

    public void cancelarArranque() {

        cancelado = true;
        
        cancelacion.countDown();

        CountDownLatch inicio = autorizacionInicio;

        if (inicio != null) {
            inicio.countDown();
        }
    }

    private void comprobarInicializacion() {

        if (estacionesPreparadas == null
                || autorizacionInicio == null) {

            throw new IllegalStateException(
                    "El sincronizador no esta inicializado"
            );
        }
    }
}