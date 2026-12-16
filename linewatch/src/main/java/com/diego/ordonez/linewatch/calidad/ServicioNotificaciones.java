package com.diego.ordonez.linewatch.calidad;

import java.util.List;
import java.util.ArrayList;

import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.diego.ordonez.linewatch.modelo.Notificacion;

@Service
public class ServicioNotificaciones {

    private final Semaphore semaphore;

    private final long timeoutMs;
    private final long tiempoEnvioMs;

    private final AtomicInteger entregadas =
            new AtomicInteger(0);

    private final AtomicInteger noEntregadas =
            new AtomicInteger(0);

    private final List<Notificacion> historial =
            new ArrayList<>();

    public ServicioNotificaciones(
            @Value("${linewatch.notificaciones-capacidad}")
            int capacidad,
            @Value("${linewatch.notificaciones-timeout}")
            long timeoutMs,
            @Value("${linewatch.notificaciones-envio-ms}")
            long tiempoEnvioMs) {

        if (capacidad <= 0) {
            throw new IllegalArgumentException(
                    "La capacidad debe ser positiva"
            );
        }

        if (timeoutMs < 0 || tiempoEnvioMs < 0) {
            throw new IllegalArgumentException(
                    "Los tiempos no pueden ser negativos"
            );
        }

        this.semaphore = new Semaphore(capacidad, true);

        this.timeoutMs = timeoutMs;
        this.tiempoEnvioMs = tiempoEnvioMs;
    }

    public Notificacion notificar(
            int numeroRonda,
            String estacion) throws InterruptedException {

        boolean permisoAdquirido = false;
        boolean registrada = false;

        try {

            permisoAdquirido = semaphore.tryAcquire(
                    timeoutMs,
                    TimeUnit.MILLISECONDS
            );

            if (!permisoAdquirido) {

                Notificacion notificacion =
                        new Notificacion(
                                numeroRonda,
                                estacion,
                                false
                        );

                registrar(notificacion);
                registrada = true;

                System.out.println(
                        "NOTIFICACION NO ENTREGADA: "
                        + estacion
                        + " | Ronda " + numeroRonda
                );

                return notificacion;
            }

            System.out.println(
                    "NOTIFICANDO A CALIDAD: "
                    + estacion
                    + " | Ronda " + numeroRonda
            );

            TimeUnit.MILLISECONDS.sleep(tiempoEnvioMs);

            Notificacion notificacion =
                    new Notificacion(
                            numeroRonda,
                            estacion,
                            true
                    );

            registrar(notificacion);
            registrada = true;

            System.out.println(
                    "NOTIFICACION ENTREGADA: "
                    + estacion
                    + " | Ronda " + numeroRonda
            );

            return notificacion;

        } catch (InterruptedException e) {

            if (!registrada) {

                registrar(
                        new Notificacion(
                                numeroRonda,
                                estacion,
                                false
                        )
                );

                System.out.println(
                        "NOTIFICACION INTERRUMPIDA: "
                        + estacion
                        + " | Ronda " + numeroRonda
                );
            }

            Thread.currentThread().interrupt();

            throw e;

        } finally {

            if (permisoAdquirido) {
                semaphore.release();
            }
        }
    }

    private synchronized void registrar(
            Notificacion notificacion) {

        historial.add(notificacion);

        if (notificacion.entregada()) {
            entregadas.incrementAndGet();
        } else {
            noEntregadas.incrementAndGet();
        }
    }

    public synchronized List<Notificacion> obtenerHistorial() {
        return List.copyOf(historial);
    }

    public int obtenerEntregadas() {
        return entregadas.get();
    }

    public int obtenerNoEntregadas() {
        return noEntregadas.get();
    }

    public int obtenerPermisosDisponibles() {
        return semaphore.availablePermits();
    }
}