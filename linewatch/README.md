# LineWatch
## Sistema de monitorización concurrente de una línea de producción

**Autor:** Diego Fabián Ordóñez Ontaneda  
**Asignatura:** Programación Concurrente  
**Titulación:** Grado en Ingeniería Informática  
**Universidad:** Universidad Alfonso X el Sabio  
**Actividad:** Ejercicio de Feedback 1  
**Proyecto:** diego_ordonez_ontaneda_np_0174559_linewatch

---

## 1. Descripción del proyecto

LineWatch es una aplicación desarrollada en Java 21 y Spring Boot 3.5.0 que simula el funcionamiento concurrente de una línea de producción industrial.

La fábrica está compuesta inicialmente por cinco estaciones:

- CORTE
- ENSAMBLAJE
- PINTURA
- CONTROL_CALIDAD
- EMPAQUETADO

Cada estación ejecuta una tarea concurrente que genera mediciones simuladas de su proceso.

El sistema organiza la producción en rondas sincronizadas mediante un Phaser.

Durante el turno, las estaciones pueden entrar en mantenimiento temporal y reincorporarse automáticamente, modificando dinámicamente el número de participantes.

Cuando una medición es defectuosa, la estación intenta enviar una notificación al sistema central de calidad, cuya capacidad simultánea está limitada mediante un Semaphore.

El coordinador centraliza las estadísticas de producción y mantiene un histórico acumulado de cada estación mediante el algoritmo de Welford.

---

## 2. Objetivos

Los principales objetivos del proyecto son:

1. Aplicar mecanismos de concurrencia de alto nivel de Java.
2. Coordinar tareas concurrentes mediante Phaser.
3. Gestionar altas y bajas dinámicas de participantes.
4. Sincronizar el arranque mediante CountDownLatch.
5. Limitar el acceso a recursos compartidos mediante Semaphore.
6. Proteger estructuras de datos compartidas.
7. Calcular estadísticas acumuladas mediante Welford.
8. Detectar anomalías utilizando rangos válidos y umbrales estadísticos.
9. Implementar una finalización controlada de los hilos.
10. Utilizar Spring Boot e inyección de dependencias.

---

## 3. Tecnologías utilizadas

| Tecnología | Versión o utilización |
|---|---|
| Java | 21 |
| Spring Boot | 3.5.0 |
| Maven | Gestión de dependencias y compilación |
| Eclipse IDE | Entorno de desarrollo |
| JUnit 5 | Pruebas automatizadas |
| Maven Surefire | Ejecución de pruebas |
| Phaser | Coordinación de rondas |
| CountDownLatch | Arranque sincronizado |
| Semaphore | Limitación de notificaciones |
| ExecutorService | Administración de hilos |
| Runnable | Ejecución de estaciones |
| Future | Supervisión de tareas |
| ReentrantLock | Protección de transiciones |
| Condition | Autorización entre rondas |
| ConcurrentHashMap | Registro concurrente |
| AtomicInteger | Contadores de notificaciones |
| AtomicReference | Registro del primer fallo |
| Java Record | Representación de datos inmutables y reducción de riesgos de concurrencia |

### Uso de Java Record

LineWatch utiliza los record de Java para representar
objetos de datos inmutables.

Esta característica permite generar automáticamente
constructores, métodos de acceso, equals(), hashCode()
y toString().

Su utilización facilita el diseño de componentes
concurrentes, ya que reduce el riesgo de modificaciones
accidentales de los datos compartidos.

Para los componentes que contienen colecciones, se
utilizan copias defensivas mediante List.copyOf()
cuando corresponde.

La aplicación se ejecuta por consola.

No necesita base de datos ni servidor web externo.

---

## 4. Arquitectura del proyecto

El proyecto está organizado por responsabilidades y utiliza componentes administrados mediante Spring Boot.

### Estructura de paquetes

```text
src/
├── main/
│   ├── java/
│   │   └── com/diego/ordonez/linewatch/
│   │       ├── config/
│   │       │   └── ExecutorConfig.java
│   │       │
│   │       ├── modelo/
│   │       │   ├── ConfiguracionEstacion.java
│   │       │   ├── MedicionRonda.java
│   │       │   ├── EstadisticaRonda.java
│   │       │   ├── HistorialEstacion.java
│   │       │   └── Notificacion.java
│   │       │
│   │       ├── carga/
│   │       │   └── CargadorEstaciones.java
│   │       │
│   │       ├── estaciones/
│   │       │   ├── EstacionTrabajo.java
│   │       │   └── DecisionMantenimiento.java
│   │       │
│   │       ├── coordinacion/
│   │       │   ├── CoordinadorLinea.java
│   │       │   ├── SincronizadorArranque.java
│   │       │   ├── AutorizacionRonda.java
│   │       │   ├── AcumuladorEstacion.java
│   │       │   └── SupervisorTurno.java
│   │       │
│   │       ├── calidad/
│   │       │   └── ServicioNotificaciones.java
│   │       │
│   │       └── LineWatchApplication.java
│   │
│   └── resources/
│       ├── application.properties
│       └── estaciones.csv
│
└── test/
    └── java/
        └── com/diego/ordonez/linewatch/
            ├── coordinacion/
            │   ├── AcumuladorEstacionTest.java
            │   ├── CierreIntegralTest.java
            │   ├── FinalizacionControladaTest.java
            │   ├── IntegracionCierreAutomaticoTest.java
            │   ├── SincronizadorArranqueTest.java
            │   └── SupervisorTurnoTest.java
            │
            └── calidad/
                └── ServicioNotificacionesTest.java
```

### Responsabilidades

**config:** configuración del ExecutorService administrado como bean de Spring.

**modelo:** representación de configuraciones, mediciones, estadísticas, históricos y notificaciones.

**carga:** lectura y validación de la configuración CSV.

**estaciones:** ejecución concurrente y decisiones de mantenimiento.

**coordinacion:** sincronización de rondas, estadísticas acumuladas y supervisión de fallos.

**calidad:** servicio de notificaciones con capacidad limitada.

---

## 5. Configuración de estaciones

Los parámetros de cada estación se leen desde:

`src/main/resources/estaciones.csv`

Contenido del archivo:

```csv
estacion,valor_min,valor_max,umbral_sigma
CORTE,18.0,22.0,3.0
ENSAMBLAJE,40.0,55.0,2.5
PINTURA,60.0,75.0,2.5
CONTROL_CALIDAD,0.0,5.0,3.0
EMPAQUETADO,10.0,20.0,2.0
```

Cada columna representa:

- `estacion`: identificador de la estación.
- `valor_min`: límite inferior de la medición.
- `valor_max`: límite superior de la medición.
- `umbral_sigma`: umbral de desviación estadística.

El componente `CargadorEstaciones` valida la cabecera, el número de columnas, los valores numéricos, los rangos y los nombres duplicados.

Las configuraciones se representan mediante objetos inmutables.

---

## 6. Configuración general

Los parámetros generales se encuentran en:

`src/main/resources/application.properties`

Configuración recomendada para una ejecución habitual:

```properties
spring.application.name=linewatch

linewatch.rondas=20

linewatch.probabilidad-parada=0.05

linewatch.mantenimiento-min=1
linewatch.mantenimiento-max=3

linewatch.notificaciones-capacidad=2
linewatch.notificaciones-timeout=500
linewatch.notificaciones-envio-ms=300

linewatch.procesamiento-min-ms=100
linewatch.procesamiento-max-ms=500

linewatch.estaciones-archivo=estaciones.csv
```

La probabilidad de mantenimiento admite valores entre 0 y 1.

Ejemplos:

- `0.0`: ninguna estación solicita mantenimiento.
- `0.05`: probabilidad del 5 %.
- `0.30`: probabilidad del 30 %.
- `1.0`: todas las estaciones activas solicitan mantenimiento.

Los parámetros `procesamiento-min-ms` y `procesamiento-max-ms` están definidos en la configuración, pero no están conectados todavía a la lógica actual de procesamiento de las estaciones.

Los cambios de configuración se aplican al reiniciar la aplicación.

---

## 7. Funcionamiento de LineWatch

### 7.1. Puesta a punto inicial

Cada estación realiza una comprobación inicial antes de producir.

El sistema utiliza CountDownLatch para impedir que comience la primera ronda hasta que todas las estaciones estén preparadas.

### 7.2. Producción concurrente

Cada estación ejecuta una tarea Runnable administrada por ExecutorService.

En cada ronda activa:

1. Espera autorización.
2. Genera una medición aleatoria.
3. Comprueba si es defectuosa.
4. Registra el resultado.
5. Intenta notificar el defecto cuando corresponde.
6. Sincroniza la finalización de su trabajo.

### 7.3. Coordinación mediante Phaser

El sistema utiliza un único Phaser durante todo el turno.

El coordinador también está registrado como participante.

El Phaser permite esperar a todas las estaciones activas antes de consolidar las estadísticas.

Las estaciones pueden abandonar temporalmente el sincronizador mediante `arriveAndDeregister()` y reincorporarse mediante `register()`.

### 7.4. Paradas técnicas

Cada estación puede solicitar mantenimiento aleatoriamente al terminar una ronda.

Durante el mantenimiento:

- No genera mediciones.
- No participa en el Phaser.
- No modifica su histórico acumulado.
- No bloquea a las demás estaciones.

La reincorporación se realiza automáticamente cuando corresponde.

### 7.5. Control de calidad

Las mediciones se consideran defectuosas cuando:

- Están fuera del rango configurado.
- Superan el umbral sigma calculado a partir del histórico anterior.

Las estaciones defectuosas intentan notificar al servicio central.

Semaphore limita el número de notificaciones simultáneas.

Si no se obtiene un permiso dentro del tiempo máximo, la notificación se registra como no entregada.

Los intentos interrumpidos también se registran como no entregados.

### 7.6. Estadísticas acumuladas

El coordinador calcula las estadísticas utilizando el algoritmo de Welford.

Se mantienen:

- Número de mediciones.
- Media acumulada.
- Desviación típica acumulada.
- Número de defectos.

El cálculo utiliza la desviación típica poblacional.

Los históricos se publican mediante instantáneas inmutables.

---

## 8. Requisitos para ejecutar el proyecto

Se necesita:

- JDK 21.
- Maven o Maven Wrapper.
- Eclipse IDE, opcional si se ejecuta desde terminal.
- Acceso a Maven Central para descargar dependencias.

Comprobar Java:

```bash
java -version
```

Comprobar Maven:

```bash
mvn -version
```

La ejecución debe utilizar JDK 21.

---

## 9. Ejecución desde Eclipse

1. Abrir Eclipse.
2. Seleccionar File > Import.
3. Seleccionar Maven > Existing Maven Projects.
4. Elegir la carpeta que contiene `pom.xml`.
5. Finalizar la importación.
6. Comprobar que se utiliza JDK 21.
7. Ejecutar Maven > Update Project.
8. Abrir `LineWatchApplication.java`.
9. Seleccionar Run As > Java Application.

La aplicación iniciará Spring Boot y ejecutará la simulación por consola.

---

## 10. Ejecución desde terminal

Situarse en la carpeta que contiene `pom.xml`.

### Windows

Compilar y ejecutar pruebas:

```powershell
.\mvnw.cmd clean test
```

Ejecutar la aplicación:

```powershell
.\mvnw.cmd spring-boot:run
```

### Linux y macOS

Compilar y ejecutar pruebas:

```bash
./mvnw clean test
```

Ejecutar:

```bash
./mvnw spring-boot:run
```

También puede utilizarse una instalación local de Maven:

```bash
mvn clean test
mvn spring-boot:run
```

---

## 11. Pruebas automatizadas

El proyecto incorpora pruebas JUnit 5 para verificar los mecanismos de concurrencia.

### 11.1. AcumuladorEstacionTest

Comprueba matemáticamente el algoritmo de Welford.

Verifica:

- Número de mediciones.
- Media acumulada.
- Desviación típica.
- Contador de defectos.

### 11.2. ServicioNotificacionesTest

Comprueba:

- Saturación del Semaphore.
- Registro de notificaciones no entregadas.
- Interrupción durante el envío.
- Liberación de permisos.
- Consistencia de los contadores.

### 11.3. FinalizacionControladaTest

Comprueba:

- Cancelación del Phaser.
- Interrupción mediante Future.cancel(true).
- Liberación de tareas bloqueadas.

### 11.4. SincronizadorArranqueTest

Comprueba:

- Cancelación durante la preparación.
- Cancelación de autorización.
- Imposibilidad de autorizar un arranque cancelado.

### 11.5. SupervisorTurnoTest

Comprueba el registro del primer fallo y la conservación de la excepción original.

### 11.6. CierreIntegralTest

Simula un fallo concurrente y comprueba la cancelación y terminación del ejecutor.

### 11.7. IntegracionCierreAutomaticoTest

Verifica la interacción entre SupervisorTurno, Phaser, CountDownLatch y ExecutorService ante un fallo simulado.

---

## 12. Resultados de las pruebas automatizadas

**Fecha de ejecución:** 16 de diciembre de 2026.

**Entorno utilizado:**

- Java 21.
- Spring Boot 3.5.0.
- Maven.
- JUnit 5.
- Maven Surefire 3.5.3.

### Comando de validación

Desde la carpeta principal del proyecto:

```powershell
.\mvnw.cmd clean test
```

### Resultado general

La ejecución completa de las pruebas produjo:

```text
Tests run: 11
Failures: 0
Errors: 0
Skipped: 0

BUILD SUCCESS
```

### Resultados por clase

| Clase de prueba | Tests | Fallos | Errores | Estado |
|---|---:|---:|---:|---|
| ServicioNotificacionesTest | 2 | 0 | 0 | SUPERADA |
| AcumuladorEstacionTest | 1 | 0 | 0 | SUPERADA |
| CierreIntegralTest | 1 | 0 | 0 | SUPERADA |
| FinalizacionControladaTest | 2 | 0 | 0 | SUPERADA |
| IntegracionCierreAutomaticoTest | 1 | 0 | 0 | SUPERADA |
| SincronizadorArranqueTest | 3 | 0 | 0 | SUPERADA |
| SupervisorTurnoTest | 1 | 0 | 0 | SUPERADA |
| **TOTAL** | **11** | **0** | **0** | **BUILD SUCCESS** |

### Resultados destacados

**Prueba de saturación del Semaphore**

Se realizaron cinco intentos concurrentes de notificación con un único permiso disponible.

Configuración:

```text
Capacidad: 1
Timeout: 10 ms
Tiempo de envío: 500 ms
```

Resultado:

```text
Notificaciones entregadas: 1
Notificaciones no entregadas: 4
Total de intentos: 5
```

La prueba verificó el control de acceso concurrente y el registro de notificaciones rechazadas.

**Prueba de interrupción del Semaphore**

Se interrumpió una notificación durante el envío.

Se comprobó que:

- El intento quedó registrado como no entregado.
- El permiso fue liberado.
- El contador de notificaciones no entregadas se actualizó.
- El historial conservó un único registro.

**Prueba matemática de Welford**

Se utilizaron las mediciones:

```text
18.0
20.0
22.0
```

Resultados esperados y comprobados:

```text
Mediciones: 3
Media: 20.0
Desviación típica: 1.632993
Defectos: 1
```

**Pruebas del Phaser**

Se verificaron:

- Cancelación mediante forceTermination().
- Interrupción real mediante Future.cancel(true).
- Liberación de tareas bloqueadas.
- Finalización de los ejecutores utilizados en las pruebas.

**Pruebas del CountDownLatch**

Se verificaron:

- Cancelación durante la espera de preparación.
- Cancelación durante la espera de autorización.
- Imposibilidad de autorizar un arranque cancelado.

**Pruebas de supervisión y cierre**

Se simuló un fallo en PINTURA mientras otra tarea esperaba en el Phaser.

Se comprobó que:

- El supervisor detectaba el fallo.
- Se conservaba la excepción original.
- Se cancelaba la coordinación.
- La tarea bloqueada terminaba.
- El ExecutorService finalizaba correctamente.

### Interpretación de los resultados

Las 11 pruebas automatizadas finalizaron satisfactoriamente.

Los resultados proporcionan evidencia del funcionamiento de los sincronizadores y de los mecanismos de protección y finalización implementados.

Las pruebas de cierre integral utilizan tareas simuladas y no constituyen una demostración formal de ausencia de bloqueos en todas las planificaciones posibles.

---

## 13. Escenarios de prueba del Phaser

Durante el desarrollo se comprobaron tres escenarios principales.

### Sin mantenimiento

```properties
linewatch.probabilidad-parada=0.0
```

Todas las estaciones permanecen activas.

### Mantenimiento aleatorio

```properties
linewatch.probabilidad-parada=0.30
```

Se observan bajas y reincorporaciones durante el turno.

### Mantenimiento total

```properties
linewatch.probabilidad-parada=1.0
linewatch.mantenimiento-min=2
linewatch.mantenimiento-max=2
```

Todas las estaciones activas solicitan mantenimiento.

El coordinador permanece como único participante del Phaser y puede consolidar rondas sin mediciones hasta que las estaciones regresen.

En la prueba extrema de diez rondas se observaron mediciones en las rondas 1, 4, 7 y 10, mientras que las rondas intermedias se consolidaron sin estaciones activas.

---

## 14. Finalización controlada

El sistema utiliza SupervisorTurno para registrar el primer fallo detectado.

La causa se conserva mediante AtomicReference.

Ante un fallo:

1. Se cancela la autorización inicial.
2. Se termina el Phaser.
3. Se solicita la interrupción de tareas pendientes.
4. Se cierra el ExecutorService.
5. Se comprueba su terminación.

Durante un cierre normal se utiliza `shutdown()`.

Ante un fallo se utiliza `shutdownNow()`, junto con `cancel(true)` sobre las tareas pendientes.

Los mecanismos de espera disponen de estrategias de interrupción, cancelación o tiempo máximo.

Las pruebas automatizadas verifican estos mecanismos en escenarios controlados.

---

## 15. Resultados de una ejecución completa

En una de las ejecuciones realizadas durante el desarrollo se obtuvieron:

- 20 rondas completadas.
- 57 mediciones registradas.
- 7 defectos detectados.
- 7 notificaciones entregadas.
- 0 notificaciones no entregadas.
- Paradas técnicas y reincorporaciones automáticas.
- Finalización correcta del ExecutorService.

La consola confirmó:

```text
Turno finalizado correctamente
Cerrando ExecutorService normalmente
ExecutorService finalizado correctamente
```

Estos resultados corresponden a una ejecución concreta y pueden variar debido al comportamiento aleatorio de la simulación.

---

## 16. Limitaciones y consideraciones

- Las mediciones son simuladas, no proceden de sensores físicos.
- Los históricos se mantienen en memoria durante el turno.
- No se utiliza una base de datos.
- El sistema no expone una API REST.
- La ejecución se controla mediante parámetros de configuración.
- Las pruebas de cierre verifican escenarios controlados.
- No se ha realizado una demostración formal de ausencia de condiciones de carrera en todas las ejecuciones posibles.
- Las notificaciones se simulan mediante tiempos de procesamiento configurables.

---
