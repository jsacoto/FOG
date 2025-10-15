# Análisis del Código SmartSurveillance.java

## Descripción General
Este código implementa una simulación de un sistema de vigilancia inteligente usando iFogSim. El sistema está diseñado para procesar video de múltiples cámaras IP distribuidas en diferentes nodos de niebla (fog nodes).

## Estructura Principal

### Componentes Principales
1. **Variables Estáticas**
```java
static List<FogDevice> fogDevices = new ArrayList<>();
static List<Sensor> sensors = new ArrayList<>();
static List<Actuator> actuators = new ArrayList<>();
static boolean CLOUD = true;
static int nodesNumber = 3;
static int cameraIpNumber = 10;
```
- Mantiene listas de dispositivos fog, sensores y actuadores
- Define 3 nodos de niebla y 10 cámaras IP por nodo

### Métodos Clave

#### 1. Main Method
- Inicializa la simulación CloudSim
- Crea un broker y la aplicación
- Configura los dispositivos fog
- Implementa el mapeo de módulos basado en latencia o uso de CPU
- Ejecuta la simulación

#### 2. selectedStageSimulation
```java
private static FogDevice selectedStageSimulation(int numberStage, FogDevice dispositivo, MinValues minValues)
```
- Implementa dos estrategias de selección:
  - Stage 1: Selección basada en latencia
  - Stage 2: Selección basada en uso de CPU
- Retorna el dispositivo fog más óptimo según el criterio seleccionado

#### 3. createFogDevices
- Crea la jerarquía de dispositivos fog:
  - Cloud (nivel superior)
  - 3 nodos fog (Fog-A, Fog-B, Fog-C)
  - Características de los nodos:
    - Fog-A: 6000 MIPS, 8000 RAM, 40ms latencia
    - Fog-B: 4000 MIPS, 4000 RAM, 80ms latencia
    - Fog-C: 2000 MIPS, 2000 RAM, 120ms latencia

#### 4. createApplication
- Define la aplicación de vigilancia
- Configura un módulo de análisis de video
- Establece el flujo de datos desde las cámaras IP
- Define la selectividad del procesamiento (20% de los frames)

### Clase Auxiliar
```java
public static class MinValues {
    public double minLatency = Double.MAX_VALUE;
    public double minCpuUsage = Double.MAX_VALUE;
    public FogDevice nearestFogDevice = null;
}
```
- Almacena los valores mínimos encontrados durante la simulación
- Mantiene referencia al dispositivo fog más óptimo

## Arquitectura del Sistema

### Niveles Jerárquicos
1. **Nivel Cloud** (Nivel 0)
   - Recursos: 44800 MIPS, 40000 RAM
   
2. **Nivel Fog** (Nivel 1)
   - Fog-A: Alta capacidad, baja latencia
   - Fog-B: Capacidad media, latencia media
   - Fog-C: Baja capacidad, alta latencia

3. **Nivel Sensores**
   - 10 cámaras IP por nodo fog
   - Latencia de sensor: 5.0 ms
   - Distribución determinística de datos

### Flujo de Datos
1. Las cámaras IP capturan video
2. Los datos se envían al módulo "Video_Analysis"
3. Se procesa el 20% de los frames (FractionalSelectivity(0.2))
4. Los resultados se procesan en el nodo fog seleccionado

## Características de Optimización

1. **Optimización por Latencia (Stage 1)**
   - Selecciona el nodo fog con menor latencia de enlace
   - Prioriza la velocidad de respuesta

2. **Optimización por CPU (Stage 2)**
   - Selecciona el nodo fog con menor utilización de CPU
   - Prioriza el balanceo de carga

## Consideraciones de Diseño
- Arquitectura jerárquica de 3 niveles
- Balanceo entre procesamiento en edge y cloud (CLOUD = true/false)
- Monitoreo de métricas clave (latencia, uso de CPU)
- Escalabilidad horizontal (múltiples nodos fog)

## Guía reproducible

### Prerrequisitos
- `Java JDK 8+` instalado y `JAVA_HOME` configurado.
- iFogSim importado en tu IDE (Eclipse/IntelliJ) o compilado con Maven/Gradle.
- Classpath configurado con librerías de CloudSim/iFogSim.

### Pasos de ejecución
- Abrir `Practica_2/Simulaciones/SmartSurveillance.java` y/o `Practica_2/SmartSurveillance2.java`.
- Revisar parámetros clave (`nodesNumber`, `cameraIpNumber`, latencias y política de selección).
- Ejecutar la clase correspondiente desde la IDE o CLI:
  - IDE: botón Run sobre la clase.
  - CLI: `javac -cp "lib/*" Practica_2\Simulaciones\SmartSurveillance.java` y `java -cp ".;lib/*" org.fog.test.perfeval.SmartSurveillance`.

### Consejos de validación
- Cambiar el `numberStage` para alternar entre latencia y CPU.
- Ajustar latencias de nodos Fog para ver su impacto.
- Verificar que los nombres de módulos/tuplas sean consistentes.

### Problemas comunes
- Classpath no configurado: añadir librerías de iFogSim/CloudSim al proyecto.
- Errores por nombres de nodos: revisar `createFogDevices`.
- Inconsistencias de mapeo: revisar `addTupleMapping` y `addAppEdge`.