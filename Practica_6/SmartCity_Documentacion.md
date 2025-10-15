# Documentación: Aislamiento y Priorización de Recursos (SmartCity)

## Descripción General
`SmartCity.java` implementa una simulación de ciudad inteligente que demuestra técnicas de aislamiento y priorización de recursos en entornos multi-tenant de computación en la niebla.

## Componentes Principales

### Clases y Estructuras
- `SmartCity`: Clase principal que configura y ejecuta la simulación
- `AppPriority`: Enumeración que define niveles de prioridad y deadlines para aplicaciones
- `PriorityResourceBroker`: Broker personalizado que implementa la priorización de recursos

### Variables de Configuración
```java
static List<FogDevice> fogDevices = new ArrayList<>();
static List<Sensor> sensors = new ArrayList<>();
static List<Actuator> actuators = new ArrayList<>();
static List<Application> applications = new ArrayList<>();

// Configuración de la topología
static int numDistricts = 4;
static int numNodesPerDistrict = 5;
static boolean CLOUD = true;

// Prioridades de aplicaciones con deadlines asociados
public enum AppPriority {
    CRITICAL(1, 100.0),    // Control de semáforos - deadline 100ms
    NORMAL(2, 500.0),      // Gestión de estacionamientos - deadline 500ms
    LOW(3, 2000.0);        // Recolección de datos de papeleras - deadline 2000ms
    // ...
}
```

## Funcionalidades Principales

### 1. Aplicaciones Multi-Tenant
La simulación implementa tres aplicaciones con diferentes niveles de prioridad:
- **Control de Semáforos** (CRITICAL): Requiere baja latencia y alta disponibilidad
- **Gestión de Estacionamientos** (NORMAL): Requisitos moderados de latencia y recursos
- **Recolección de Datos de Papeleras** (LOW): Tolerante a latencias altas

### 2. Broker de Priorización de Recursos
```java
static class PriorityResourceBroker extends ModulePlacement {
    private Map<String, AppPriority> appPriorities;
    private Map<String, Double> appDeadlines;
    private Map<String, Double> slaViolations;
    private Map<String, Integer> deadlineViolations;
    // ...
}
```

El broker implementa:
- Asignación de recursos basada en prioridades
- Monitoreo de cumplimiento de SLA y deadlines
- Reubicación de módulos en caso de violaciones de SLA

### 3. Topología de Ciudad Inteligente
La simulación crea una topología jerárquica que representa una ciudad con:
- Cloud central
- Servidores proxy por distrito
- Nodos fog distribuidos por la ciudad
- Sensores y actuadores para cada aplicación

### 4. Métricas de Evaluación
```java
private static void printSLAComplianceMetrics(PriorityResourceBroker priorityBroker) {
    // Imprime métricas de cumplimiento de SLA para cada aplicación
}
```

## Ejecución y Resultados
La simulación demuestra cómo el broker de priorización:
- Asigna recursos óptimos a aplicaciones críticas
- Garantiza el cumplimiento de SLA según prioridades
- Balancea recursos entre aplicaciones competidoras

## Guía reproducible

### Prerrequisitos
- `Java JDK 8+` instalado y `JAVA_HOME` configurado.
- iFogSim importado en tu IDE (Eclipse/IntelliJ) o compilado con Maven/Gradle.
- Classpath configurado con librerías de CloudSim/iFogSim.

### Pasos de ejecución
- Abrir `Practica_6/Simulaciones/SmartCity.java`.
- Revisar parámetros clave (`numDistricts`, `numNodesPerDistrict`, prioridades en `AppPriority`).
- Ejecutar `SmartCity.main()` desde la IDE o CLI:
  - IDE: botón Run sobre la clase.
  - CLI: `javac -cp "lib/*" Practica_6\Simulaciones\SmartCity.java` y `java -cp ".;lib/*" org.fog.test.perfeval.SmartCity`.

### Consejos de validación
- Ajustar prioridades y deadlines para observar cumplimiento de SLA.
- Modificar la topología de distrito/nodos para probar escalabilidad.
- Verificar consistencia de nombres de módulos y tuplas.

### Problemas comunes
- Classpath no configurado: añadir librerías de iFogSim/CloudSim al proyecto.
- Violaciones de SLA inesperadas: revisar la lógica del broker y latencias.