# Documentación: Optimización Multi-Objetivo (IIoT)

## Descripción General
`IIoT.java` implementa una simulación de fábrica inteligente (Industrial Internet of Things) que demuestra técnicas de optimización multi-objetivo utilizando algoritmos genéticos para balancear latencia, energía y costo.

## Componentes Principales

### Clases y Estructuras
- `IIoT`: Clase principal que configura y ejecuta la simulación
- `GeneticAlgorithmOptimizer`: Implementa el algoritmo genético para optimización multi-objetivo
- `Individual`: Representa una solución candidata en el algoritmo genético
- `OptimalSolution`: Almacena la mejor solución encontrada

### Variables de Configuración
```java
// Configuración de fábrica
static int numProductionLines = 2;
static int numStationsPerLine = 3;
static int numEdgeGateways = 2;
static boolean CLOUD_ENABLED = true;

// Parámetros de optimización multi-objetivo
static double w1 = 0.4; // Peso latencia
static double w2 = 0.3; // Peso energía  
static double w3 = 0.3; // Peso costo monetario

// Algoritmo Genético
static int POPULATION_SIZE = 10;
static int MAX_GENERATIONS = 20;
static double MUTATION_RATE = 0.1;
static double CROSSOVER_RATE = 0.8;
```

## Funcionalidades Principales

### 1. Topología de Fábrica Inteligente
La simulación crea una topología jerárquica compleja que representa una fábrica con:
- Cloud público
- Edge cloud privado
- Gateways edge de fábrica
- Controladores de línea de producción
- Controladores de estación
- Sensores y actuadores

### 2. Aplicación de Control de Calidad
```java
application.addAppModule("vision_processor", 300, 1024, 200);
application.addAppModule("defect_classifier", 250, 512, 150);
application.addAppModule("quality_analyzer", 200, 256, 100);
application.addAppModule("alert_manager", 50, 128, 25);
```

La aplicación procesa imágenes para detectar defectos en productos y tomar acciones correctivas.

### 3. Algoritmo Genético para Optimización Multi-Objetivo
```java
static class GeneticAlgorithmOptimizer {
    // ...
    public OptimalSolution optimize() {
        // Generar población inicial
        // Evaluar fitness
        // Evolucionar población
        // Retornar mejor solución
    }
    // ...
}
```

El algoritmo genético:
- Genera soluciones candidatas (asignaciones de módulos a dispositivos)
- Evalúa cada solución según múltiples objetivos (latencia, energía, costo)
- Evoluciona la población mediante selección, cruce y mutación
- Encuentra el frente de Pareto de soluciones óptimas

### 4. Escenarios de Optimización
La simulación ejecuta cuatro escenarios con diferentes pesos para los objetivos:
1. **Prioridad en Latencia**: w1=0.7, w2=0.2, w3=0.1
2. **Prioridad en Energía**: w1=0.2, w2=0.7, w3=0.1
3. **Prioridad en Costo**: w1=0.2, w2=0.1, w3=0.7
4. **Balance Equilibrado**: w1=0.33, w2=0.33, w3=0.34

### 5. Análisis del Frente de Pareto
```java
private static void generateParetoFrontAnalysis() {
    // Genera y visualiza el frente de Pareto
}
```

## Ejecución y Resultados
La simulación demuestra:
- Cómo diferentes pesos producen diferentes soluciones óptimas
- El compromiso (trade-off) entre latencia, energía y costo
- La efectividad del algoritmo genético para encontrar soluciones óptimas en problemas multi-objetivo

## Guía reproducible

### Prerrequisitos
- `Java JDK 8+` instalado y `JAVA_HOME` configurado.
- iFogSim importado en tu IDE (Eclipse/IntelliJ) o compilado con Maven/Gradle.
- Classpath configurado con librerías de CloudSim/iFogSim.

### Pasos de ejecución
- Abrir `Practica_7/Simulaciones/IIoT.java`.
- Revisar parámetros clave (topología de fábrica, `CLOUD_ENABLED`, pesos `w1/w2/w3`, y parámetros del GA).
- Ejecutar `IIoT.main()` desde la IDE o CLI:
  - IDE: botón Run sobre la clase.
  - CLI: `javac -cp "lib/*" Practica_7\Simulaciones\IIoT.java` y `java -cp ".;lib/*" org.fog.test.perfeval.IIoT`.

### Consejos de validación
- Probar diferentes combinaciones de pesos para observar el frente de Pareto.
- Ajustar `POPULATION_SIZE` y `MAX_GENERATIONS` para explorar convergencia.
- Verificar consistencia de nombres de módulos y tuplas.

### Problemas comunes
- Classpath no configurado: añadir librerías de iFogSim/CloudSim al proyecto.
- Resultados inconsistentes: revisar inicialización de población y funciones de fitness.