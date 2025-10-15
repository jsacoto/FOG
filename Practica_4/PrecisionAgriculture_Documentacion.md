# Documentación: Optimización Energética (PrecisionAgriculture)

## Descripción General
`PrecisionAgriculture.java` implementa una simulación de agricultura de precisión que demuestra técnicas de optimización energética en entornos de computación en la niebla. La simulación modela un sistema de monitoreo y control de riego para campos agrícolas.

## Componentes Principales

### Clases y Estructuras
- `PrecisionAgriculture`: Clase principal que configura y ejecuta la simulación
- `PerformancePolicy`: Política de colocación de módulos orientada al rendimiento
- `EnergySavingPolicy`: Política de colocación de módulos orientada al ahorro energético

### Variables de Configuración
```java
static List<FogDevice> fogDevices = new ArrayList<>();
static List<Sensor> sensors = new ArrayList<>();
static List<Actuator> actuators = new ArrayList<>();
static int numOfCamps = 16;
static int numOfSensorsPerCamp = 10;
static boolean ENERGY_SAVING_MODE = false; // true para Modo Ahorro Energético
```

## Funcionalidades Principales

### 1. Topología de Red
La simulación crea una topología jerárquica de tres niveles:
- **Cloud**: Nivel superior con alta capacidad de procesamiento
- **Gateways**: Nivel intermedio (uno por campo)
- **Sensores y Actuadores**: Nivel inferior (múltiples por campo)

### 2. Aplicación de Agricultura de Precisión
```java
application.addAppModule("sensorDataProcessor", 10);
application.addAppModule("irrigationController", 10);
application.addAppModule("dataAggregator", 10);
application.addAppModule("alertSystem", 10);
```

La aplicación procesa datos de humedad del suelo y controla sistemas de riego automáticamente.

### 3. Políticas de Optimización Energética

#### Modo Rendimiento (Performance Mode)
- Distribuye módulos entre dispositivos edge para minimizar latencia
- Prioriza la velocidad de respuesta y el rendimiento
- Utiliza todos los dispositivos disponibles

#### Modo Ahorro Energético (Energy Saving Mode)
- Consolida cargas en el mínimo número de nodos posible
- Utiliza un umbral de carga (ENERGY_THRESHOLD = 0.7) para determinar cuándo usar nuevos nodos
- Identifica dispositivos que pueden entrar en modo de bajo consumo

### 4. Métricas y Evaluación
La simulación genera un informe de optimización energética que incluye:
- Dispositivos activos vs. inactivos
- Potencial de ahorro energético
- Distribución de carga entre dispositivos

## Ejecución y Resultados
La simulación ejecuta dos escenarios:
1. **Escenario A**: Modo Rendimiento (Performance Mode)
2. **Escenario B**: Modo Ahorro Energético (Energy Saving Mode)

Los resultados muestran el compromiso (trade-off) entre rendimiento y consumo energético.

## Guía reproducible

### Prerrequisitos
- `Java JDK 8+` instalado y `JAVA_HOME` configurado.
- iFogSim importado en tu IDE (Eclipse/IntelliJ) o compilado con Maven/Gradle.
- Classpath configurado con librerías de CloudSim/iFogSim.

### Pasos de ejecución
- Abrir `Practica_4/Simulaciones/PrecisionAgriculture.java`.
- Revisar parámetros clave (`numOfCamps`, `numOfSensorsPerCamp`, `ENERGY_SAVING_MODE`).
- Ejecutar `PrecisionAgriculture.main()` desde la IDE o CLI:
  - IDE: botón Run sobre la clase.
  - CLI: `javac -cp "lib/*" Practica_4\Simulaciones\PrecisionAgriculture.java` y `java -cp ".;lib/*" org.fog.test.perfeval.PrecisionAgriculture`.

### Consejos de validación
- Alternar `ENERGY_SAVING_MODE` para comparar escenarios.
- Ajustar número de sensores por campo para analizar consumo.
- Verificar consistencia de nombres de módulos y tuplas.

### Problemas comunes
- Classpath no configurado: añadir librerías de iFogSim/CloudSim al proyecto.
- Errores por umbrales/latencias: revisar configuraciones de políticas y topología.