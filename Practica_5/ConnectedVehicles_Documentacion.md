# Documentación: Manejo de la Movilidad (ConnectedVehicles)

## Descripción General
`ConnectedVehicles.java` implementa una simulación de vehículos conectados que demuestra técnicas de manejo de movilidad en entornos de computación en la niebla. La simulación está basada en el ejemplo `TranslationServiceFog.java` de iFogSim.

## Componentes Principales

### Clases y Estructuras
- `ConnectedVehicles`: Clase principal que configura y ejecuta la simulación
- `LocationHandler`: Gestiona la ubicación de los dispositivos móviles
- `MobilityController`: Controla la migración de servicios entre dispositivos fog

### Variables de Configuración
```java
static List<FogDevice> fogDevices = new ArrayList<FogDevice>();
static List<Sensor> sensors = new ArrayList<Sensor>();
static List<Actuator> actuators = new ArrayList<Actuator>();
static Map<Integer, Integer> userMobilityPattern = new HashMap<Integer, Integer>();
static LocationHandler locator;

static boolean CLOUD = false;
static boolean MIGRATION_ENABLED = true;
static double SENSOR_TRANSMISSION_TIME = 10;
static int numberOfMobileUser = 3; // Número de vehículos
static boolean RANDOM_MOBILITY = true;
static boolean RENEW_DATASET = true;
```

## Funcionalidades Principales

### 1. Gestión de Movilidad
La simulación utiliza el `LocationHandler` y `MobilityController` para:
- Rastrear la posición de los vehículos en tiempo real
- Determinar el dispositivo fog más cercano a cada vehículo
- Migrar servicios entre dispositivos fog cuando los vehículos se mueven

### 2. Generación de Patrones de Movilidad
```java
private static void createRandomMobilityDatasets(int mobilityModel, String datasetReference, boolean renewDataset)
```
- Genera conjuntos de datos de movilidad aleatorios para cada vehículo
- Soporta diferentes modelos de movilidad (direccional, aleatorio)

### 3. Aplicación de Vehículos Conectados
```java
application.addAppModule("clientModule", 10);
application.addAppModule("processingModule", 10);
application.addAppModule("storageModule", 10);
```

La aplicación procesa datos de sensores de vehículos y envía comandos de actuación.

### 4. Escenarios de Migración
La simulación ejecuta dos escenarios:
1. **Escenario A**: Sin migración (servicios fijos en un RSU)
2. **Escenario B**: Con migración (servicios migran entre RSUs según la posición del vehículo)

## Ejecución y Resultados
```java
private static void compareScenarios() {
    Log.printLine("\n=== COMPARACIÓN DE ESCENARIOS ===");
    Log.printLine("Escenario A (Sin Migración):");
    Log.printLine("  - Latencia variable según distancia al RSU fijo");
    Log.printLine("  - Sin overhead de migración");
    Log.printLine("  - Servicio siempre disponible");

    Log.printLine("\nEscenario B (Con Migración):");
    Log.printLine("  - Latencia optimizada (servicio siempre cercano)");
    Log.printLine("  - Overhead durante transferencias de estado");
    Log.printLine("  - Posibles interrupciones breves en handovers");

    Log.printLine("\nConclusión:");
    Log.printLine("  - Migración reduce latencia promedio");
    Log.printLine("  - Trade-off entre latencia y overhead");
    Log.printLine("  - Ideal para servicios críticos de vehículos");
}
```

Los resultados muestran el compromiso entre latencia y overhead de migración.

## Guía reproducible

### Prerrequisitos
- `Java JDK 8+` instalado y `JAVA_HOME` configurado.
- iFogSim importado en tu IDE (Eclipse/IntelliJ) o compilado con Maven/Gradle.
- Classpath configurado con librerías de CloudSim/iFogSim.

### Pasos de ejecución
- Abrir `Practica_5/Simulaciones/ConnectedVehicles.java`.
- Revisar parámetros clave (`numberOfMobileUser`, `MIGRATION_ENABLED`, `RANDOM_MOBILITY`).
- Ejecutar `ConnectedVehicles.main()` desde la IDE o CLI:
  - IDE: botón Run sobre la clase.
  - CLI: `javac -cp "lib/*" Practica_5\Simulaciones\ConnectedVehicles.java` y `java -cp ".;lib/*" org.fog.test.perfeval.ConnectedVehicles`.

### Consejos de validación
- Cambiar `MIGRATION_ENABLED` para comparar escenarios con/sin migración.
- Ajustar patrones de movilidad y verificar latencia resultante.
- Verificar consistencia de nombres de módulos y tuplas.

### Problemas comunes
- Classpath no configurado: añadir librerías de iFogSim/CloudSim al proyecto.
- Errores en datasets de movilidad: revisar `createRandomMobilityDatasets` y rutas.