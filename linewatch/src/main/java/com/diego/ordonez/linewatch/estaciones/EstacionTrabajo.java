package com.diego.ordonez.linewatch.estaciones;

import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import com.diego.ordonez.linewatch.coordinacion.AutorizacionRonda;
import com.diego.ordonez.linewatch.coordinacion.CoordinadorLinea;
import com.diego.ordonez.linewatch.coordinacion.SincronizadorArranque;
import com.diego.ordonez.linewatch.modelo.ConfiguracionEstacion;
import com.diego.ordonez.linewatch.modelo.MedicionRonda;
import com.diego.ordonez.linewatch.calidad.ServicioNotificaciones;
import com.diego.ordonez.linewatch.modelo.HistorialEstacion;
import com.diego.ordonez.linewatch.coordinacion.SupervisorTurno;

public class EstacionTrabajo implements Runnable {

    private final ConfiguracionEstacion configuracion;
    private final SincronizadorArranque sincronizador;
    private final CoordinadorLinea coordinador;

    private final int totalRondas;
    private final double probabilidadParada;
    private final int mantenimientoMin;
    private final int mantenimientoMax;
    private final ServicioNotificaciones servicioNotificaciones;
    private final SupervisorTurno supervisor;

    public EstacionTrabajo(
            ConfiguracionEstacion configuracion,
            SincronizadorArranque sincronizador,
            CoordinadorLinea coordinador,
            int totalRondas,
            double probabilidadParada,
            int mantenimientoMin,
            int mantenimientoMax,
            ServicioNotificaciones servicioNotificaciones,
            SupervisorTurno supervisor) {

        if (configuracion == null
                || sincronizador == null
                || coordinador == null) {

            throw new IllegalArgumentException(
                    "Las dependencias son obligatorias"
            );
        }

        if (totalRondas <= 0) {
            throw new IllegalArgumentException(
                    "El numero de rondas debe ser positivo"
            );
        }

        if (!Double.isFinite(probabilidadParada)
                || probabilidadParada < 0.0
                || probabilidadParada > 1.0) {

            throw new IllegalArgumentException(
                    "La probabilidad debe estar entre 0 y 1"
            );
        }

        if (mantenimientoMin <= 0
                || mantenimientoMax < mantenimientoMin
                || mantenimientoMax == Integer.MAX_VALUE) {

            throw new IllegalArgumentException(
                    "La duracion del mantenimiento no es valida"
            );
            
        }
        if (servicioNotificaciones == null) {
            throw new IllegalArgumentException(
                    "El servicio de notificaciones es obligatorio"
            );
            
        }
        
        if (supervisor == null) {
            throw new IllegalArgumentException(
                    "El supervisor es obligatorio"
            );
        }

        this.configuracion = configuracion;
        this.sincronizador = sincronizador;
        this.coordinador = coordinador;
        this.totalRondas = totalRondas;
        this.probabilidadParada = probabilidadParada;
        this.mantenimientoMin = mantenimientoMin;
        this.mantenimientoMax = mantenimientoMax;
        this.servicioNotificaciones = servicioNotificaciones;
        this.supervisor = supervisor;
    }

    @Override
    public void run() {

        try {

            realizarPuestaAPunto();

            sincronizador.estacionPreparada();

            sincronizador.esperarAutorizacion();

            int ronda = 1;

            while (ronda <= totalRondas) {

                if (Thread.currentThread().isInterrupted()) {
                    break;
                }

                AutorizacionRonda autorizacion =
                        coordinador.esperarRonda(
                                configuracion.nombre(),
                                ronda
                        );

                if (autorizacion.numeroRonda() < 0) {
                    break;
                }

                ronda = autorizacion.numeroRonda();

                if (!autorizacion.activa()) {

                    System.out.println(
                            configuracion.nombre()
                            + " en mantenimiento durante ronda "
                            + ronda
                    );

                    ronda++;
                    continue;
                }

                double valor = generarMedicion();

                HistorialEstacion historialAnterior =
                        coordinador.obtenerHistorialEstacion(
                                configuracion.nombre()
                        );

                boolean fueraDeRango =
                        valor < configuracion.valorMin()
                        || valor > configuracion.valorMax();

                boolean fueraDeSigma = false;

                if (historialAnterior.numMediciones() >= 2
                        && historialAnterior.desviacionAcumulada() > 0.0) {

                    double distancia =
                            Math.abs(
                                    valor - historialAnterior.mediaAcumulada()
                            );

                    double limite =
                            configuracion.umbralSigma()
                            * historialAnterior.desviacionAcumulada();

                    fueraDeSigma = distancia > limite;
                }

                boolean defectuosa =
                        fueraDeRango || fueraDeSigma;

                MedicionRonda medicion = new MedicionRonda(
                        configuracion.nombre(),
                        ronda,
                        valor,
                        defectuosa
                );

                coordinador.registrarMedicion(medicion);
                
                if (defectuosa) {

                    servicioNotificaciones.notificar(
                            ronda,
                            configuracion.nombre()
                    );
                }

                System.out.printf(
                        "%s | Ronda %d | Valor %.2f%n",
                        configuracion.nombre(),
                        ronda,
                        valor
                );

                evaluarMantenimiento(ronda);

                coordinador.estacionTerminaMedicion(
                        configuracion.nombre(),
                        ronda
                );

                ronda++;
            }

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            supervisor.registrarFallo(e);

            System.err.println(
                    configuracion.nombre()
                    + " interrumpida durante el turno"
            );
        } catch (RuntimeException e) {

            supervisor.registrarFallo(e);

            System.err.println(
                    "Error en la estacion "
                    + configuracion.nombre()
                    + ": " + e.getMessage()
            );

            throw e;
        }
    }

    private void realizarPuestaAPunto()
            throws InterruptedException {

        int tiempoPreparacion = ThreadLocalRandom.current()
                .nextInt(200, 801);

        TimeUnit.MILLISECONDS.sleep(tiempoPreparacion);

        System.out.println(
                configuracion.nombre() + " preparada"
        );
    }

    private double generarMedicion() {

        double minimo = configuracion.valorMin();
        double maximo = configuracion.valorMax();

        double centro = minimo + (maximo - minimo) / 2.0;

        double amplitud = maximo - minimo;

        double ruido = ThreadLocalRandom.current()
                .nextGaussian() * amplitud * 0.20;

        return centro + ruido;
    }

    private void evaluarMantenimiento(int ronda) {

        if (ronda >= totalRondas) {
            return;
        }

        if (ThreadLocalRandom.current().nextDouble()
                < probabilidadParada) {

            int duracion = ThreadLocalRandom.current()
                    .nextInt(
                            mantenimientoMin,
                            mantenimientoMax + 1
                    );

            coordinador.solicitarMantenimiento(
                    new DecisionMantenimiento(
                            configuracion.nombre(),
                            ronda,
                            duracion
                    )
            );
        }
    }
}