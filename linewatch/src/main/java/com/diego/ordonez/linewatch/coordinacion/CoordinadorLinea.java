package com.diego.ordonez.linewatch.coordinacion;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.Phaser;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

import org.springframework.stereotype.Service;

import com.diego.ordonez.linewatch.estaciones.DecisionMantenimiento;
import com.diego.ordonez.linewatch.modelo.EstadisticaRonda;
import com.diego.ordonez.linewatch.modelo.MedicionRonda;
import com.diego.ordonez.linewatch.modelo.HistorialEstacion;

@Service
public class CoordinadorLinea {

    private static final long TIMEOUT_SEGUNDOS = 15;

    private final Phaser phaser = new Phaser(1);

    private final ConcurrentMap<String, MedicionRonda> pendientes =
            new ConcurrentHashMap<>();

    private final ConcurrentMap<String, DecisionMantenimiento> decisiones =
            new ConcurrentHashMap<>();

    private final List<EstadisticaRonda> historial =
            new ArrayList<>();

    private final Set<String> activas = new HashSet<>();

    private final Map<String, Integer> reincorporaciones =
            new HashMap<>();

    private final ReentrantLock lock = new ReentrantLock();

    private final Condition cambioRonda = lock.newCondition();

    private int rondaAutorizada = 0;

    private boolean inicializado = false;

    private volatile boolean finalizado = false;
    
    private final Map<String, AcumuladorEstacion> acumuladores =
            new HashMap<>();

    private volatile Map<String, HistorialEstacion> historicosPublicados =
            Map.of();

    public void registrarEstaciones(List<String> nombres) {

        lock.lock();

        try {

            if (inicializado) {
                throw new IllegalStateException(
                        "El coordinador ya esta inicializado"
                );
            }

            if (nombres == null || nombres.isEmpty()) {
                throw new IllegalArgumentException(
                        "Debe existir al menos una estacion"
                );
            }

            if (nombres.stream().anyMatch(
                    nombre -> nombre == null || nombre.isBlank())) {

                throw new IllegalArgumentException(
                        "Nombre de estacion no valido"
                );
            }

            if (new HashSet<>(nombres).size() != nombres.size()) {
                throw new IllegalArgumentException(
                        "Existen estaciones duplicadas"
                );
            }

            activas.addAll(nombres);
            
            for (String nombre : nombres) {

                acumuladores.put(
                        nombre,
                        new AcumuladorEstacion(nombre)
                );
            }

            phaser.bulkRegister(nombres.size());

            inicializado = true;

        } finally {
            lock.unlock();
        }
    }

    public void registrarMedicion(MedicionRonda medicion) {

        if (finalizado) {
            throw new IllegalStateException(
                    "El turno ha finalizado"
            );
        }

        MedicionRonda anterior =
                pendientes.putIfAbsent(
                        medicion.estacion(),
                        medicion
                );

        if (anterior != null) {
            throw new IllegalStateException(
                    "Medicion duplicada: " + medicion.estacion()
            );
        }
    }

    public void solicitarMantenimiento(
            DecisionMantenimiento decision) {

        if (finalizado) {
            throw new IllegalStateException(
                    "El turno ha finalizado"
            );
        }

        DecisionMantenimiento anterior =
                decisiones.putIfAbsent(
                        decision.estacion(),
                        decision
                );

        if (anterior != null) {
            throw new IllegalStateException(
                    "Solicitud duplicada: " + decision.estacion()
            );
        }
    }

    private void esperarAvance(int fase)
            throws InterruptedException {

        if (fase < 0 || finalizado) {
            throw new IllegalStateException(
                    "La coordinacion esta finalizada"
            );
        }

        try {

            int resultado = phaser.awaitAdvanceInterruptibly(
                    fase,
                    TIMEOUT_SEGUNDOS,
                    TimeUnit.SECONDS
            );

            if (resultado < 0 || finalizado) {
                throw new IllegalStateException(
                        "El Phaser ha sido cancelado"
                );
            }

        } catch (TimeoutException e) {

            finalizarCoordinacion();

            throw new IllegalStateException(
                    "Tiempo de espera agotado en el Phaser",
                    e
            );
        }
    }

    public void estacionTerminaMedicion(
            String estacion,
            int ronda) throws InterruptedException {

        if (finalizado) {
            throw new IllegalStateException(
                    "El turno ha finalizado"
            );
        }

        DecisionMantenimiento decision =
                decisiones.get(estacion);

        if (decision != null && decision.ronda() != ronda) {
            throw new IllegalStateException(
                    "Solicitud de mantenimiento fuera de ronda"
            );
        }

        int fase;

        if (decision != null) {

            fase = phaser.arriveAndDeregister();

        } else {

            fase = phaser.arrive();
        }

        esperarAvance(fase);
    }

    public void esperarMediciones()
            throws InterruptedException {

        if (finalizado) {
            throw new IllegalStateException(
                    "El turno ha finalizado"
            );
        }

        int fase = phaser.arrive();

        esperarAvance(fase);
    }

    public synchronized void consolidarRonda(int ronda) {

        if (finalizado) {
            throw new IllegalStateException(
                    "No se puede consolidar un turno finalizado"
            );
        }

        List<MedicionRonda> mediciones =
                new ArrayList<>(pendientes.values());

        int esperadas;

        lock.lock();

        try {
            esperadas = activas.size();
        } finally {
            lock.unlock();
        }

        if (mediciones.size() != esperadas) {
            throw new IllegalStateException(
                    "Ronda " + ronda
                    + ": mediciones esperadas "
                    + esperadas
                    + ", recibidas "
                    + mediciones.size()
            );
        }

        for (MedicionRonda medicion : mediciones) {

            if (medicion.numeroRonda() != ronda) {
                throw new IllegalStateException(
                        "Medicion perteneciente a otra ronda"
                );
            }
        }

        int defectos = Math.toIntExact(
                mediciones.stream()
                        .filter(MedicionRonda::defectuosa)
                        .count()
        );

        EstadisticaRonda estadistica =
                new EstadisticaRonda(
                        ronda,
                        mediciones,
                        defectos
                );
        for (MedicionRonda medicion : mediciones) {

            AcumuladorEstacion acumulador =
                    acumuladores.get(medicion.estacion());

            if (acumulador == null) {
                throw new IllegalStateException(
                        "Estacion desconocida: " + medicion.estacion()
                );
            }

            acumulador.registrar(
                    medicion.valor(),
                    medicion.defectuosa()
            );
        }

        Map<String, HistorialEstacion> nuevosHistoricos =
                new HashMap<>();

        for (Map.Entry<String, AcumuladorEstacion> entrada :
                acumuladores.entrySet()) {

            nuevosHistoricos.put(
                    entrada.getKey(),
                    entrada.getValue().obtenerHistorial()
            );
        }

        historicosPublicados = Map.copyOf(nuevosHistoricos);

        historial.add(estadistica);

        pendientes.clear();

        System.out.println(
                "Ronda " + ronda
                + " consolidada. Mediciones: "
                + mediciones.size()
                + " | Defectos: "
                + defectos
        );
    }

    public void procesarMantenimiento(
            int ronda,
            int totalRondas) {

        lock.lock();

        try {

            if (finalizado) {
                return;
            }

            int siguienteRonda = ronda + 1;

            if (siguienteRonda > totalRondas) {
                decisiones.clear();
                return;
            }

            if (phaser.getUnarrivedParties()
                    != phaser.getRegisteredParties()) {

                throw new IllegalStateException(
                        "Transicion fuera del limite entre rondas"
                );
            }

            for (DecisionMantenimiento decision :
                    decisiones.values()) {

                if (decision.ronda() != ronda) {
                    throw new IllegalStateException(
                            "Solicitud fuera de ronda"
                    );
                }

                String nombre = decision.estacion();

                if (!activas.remove(nombre)) {
                    throw new IllegalStateException(
                            "Estacion inactiva solicita mantenimiento"
                    );
                }

                int regreso =
                        siguienteRonda + decision.duracion();

                reincorporaciones.put(nombre, regreso);

                System.out.println(
                        "BAJA: " + nombre
                        + " | Regresa en ronda " + regreso
                );
            }

            decisiones.clear();

            List<String> regresan = new ArrayList<>();

            for (Map.Entry<String, Integer> entrada :
                    reincorporaciones.entrySet()) {

                if (entrada.getValue() <= siguienteRonda) {
                    regresan.add(entrada.getKey());
                }
            }

            for (String nombre : regresan) {

                phaser.register();

                activas.add(nombre);

                reincorporaciones.remove(nombre);

                System.out.println(
                        "REINCORPORACION: " + nombre
                        + " | Ronda " + siguienteRonda
                );
            }

            int participantesEsperados = activas.size() + 1;

            if (phaser.getRegisteredParties()
                    != participantesEsperados) {

                throw new IllegalStateException(
                        "Numero incorrecto de participantes"
                );
            }

            if (phaser.getUnarrivedParties()
                    != participantesEsperados) {

                throw new IllegalStateException(
                        "La fase no esta preparada para continuar"
                );
            }

            System.out.println(
                    "Estaciones activas en ronda "
                    + siguienteRonda
                    + ": " + activas.size()
            );

            System.out.println(
                    "Participantes Phaser: "
                    + phaser.getRegisteredParties()
            );

        } finally {
            lock.unlock();
        }
    }

    public void iniciarPrimeraRonda() {

        autorizarRonda(1);
    }

    public void autorizarRonda(int ronda) {

        lock.lock();

        try {

            if (finalizado) {
                return;
            }

            if (ronda != rondaAutorizada + 1) {
                throw new IllegalStateException(
                        "Orden incorrecto de rondas"
                );
            }

            rondaAutorizada = ronda;

            cambioRonda.signalAll();

        } finally {
            lock.unlock();
        }
    }

    public AutorizacionRonda esperarRonda(
            String estacion,
            int rondaSolicitada)
            throws InterruptedException {

        lock.lockInterruptibly();

        try {

            while (!finalizado
                    && rondaAutorizada < rondaSolicitada) {

                cambioRonda.await();
            }

            if (finalizado) {
                return new AutorizacionRonda(-1, false);
            }

            return new AutorizacionRonda(
                    rondaAutorizada,
                    activas.contains(estacion)
            );

        } finally {
            lock.unlock();
        }
    }

    public boolean estaFinalizado() {
        return finalizado;
    }

    public int obtenerParticipantes() {
        return phaser.getRegisteredParties();
    }

    public synchronized List<EstadisticaRonda> obtenerHistorial() {
        return List.copyOf(historial);
    }

    public void finalizarCoordinacion() {

        lock.lock();

        try {

            finalizado = true;

            phaser.forceTermination();

            cambioRonda.signalAll();

        } finally {
            lock.unlock();
        }
    }
    public int esperarRondaActual(int rondaSolicitada)
            throws InterruptedException {

        lock.lockInterruptibly();

        try {

            while (!finalizado
                    && rondaAutorizada < rondaSolicitada) {

                cambioRonda.await();
            }

            if (finalizado) {
                return -1;
            }

            return rondaAutorizada;

        } finally {
            lock.unlock();
        }
    }
    public boolean estaActiva(String estacion) {

        lock.lock();

        try {
            return activas.contains(estacion);
        } finally {
            lock.unlock();
        }
    }
    public HistorialEstacion obtenerHistorialEstacion(
            String estacion) {

        HistorialEstacion historial =
                historicosPublicados.get(estacion);

        if (historial == null) {
            return new HistorialEstacion(
                    estacion,
                    0,
                    0.0,
                    0.0,
                    0
            );
        }

        return historial;
    }
    
    public int obtenerParticipantesPendientes() {
        return phaser.getUnarrivedParties();
    }
}