package com.diego.ordonez.linewatch.coordinacion;

import java.util.concurrent.atomic.AtomicReference;

import org.springframework.stereotype.Component;

@Component
public class SupervisorTurno {

    private final AtomicReference<Throwable> fallo =
            new AtomicReference<>();

    private final CoordinadorLinea coordinador;
    private final SincronizadorArranque sincronizador;

    public SupervisorTurno(
            CoordinadorLinea coordinador,
            SincronizadorArranque sincronizador) {

        this.coordinador = coordinador;
        this.sincronizador = sincronizador;
    }

    public void registrarFallo(Throwable causa) {

        if (fallo.compareAndSet(null, causa)) {

            System.err.println(
                    "FALLO DETECTADO: " + causa.getMessage()
            );

            sincronizador.cancelarArranque();

            coordinador.finalizarCoordinacion();
        }
    }

    public void comprobarFallo() {

        Throwable causa = fallo.get();

        if (causa != null) {
            throw new IllegalStateException(
                    "El turno ha fallado",
                    causa
            );
        }
    }
}
