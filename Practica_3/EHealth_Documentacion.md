# Simulación EHealth en iFogSim

Documentación técnica de los módulos de simulación de aplicaciones de salud electrónica (EHealth) implementados en iFogSim.

## Descripción General

Este conjunto de archivos implementa diferentes escenarios de simulación para una aplicación de salud electrónica (EHealth) utilizando el framework iFogSim. La aplicación está diseñada para monitorear datos de salud de pacientes, procesarlos y almacenarlos en registros médicos. Se presentan tres implementaciones diferentes:

1. **EHealth.java**: Implementación base que permite elegir entre despliegue centralizado o distribuido.
2. **EHealthCentralized.java**: Implementación específica para un escenario centralizado donde todos los microservicios se ejecutan en la nube.
3. **EHealthDistributed.java**: Implementación específica para un escenario distribuido donde los microservicios se distribuyen en diferentes niveles de la jerarquía de dispositivos fog.

## Funcionalidades principales

### Componentes comunes en las tres implementaciones

- **Microservicios de la aplicación**:
  - `client`: Módulo cliente que recibe datos de los sensores.
  - `ms-ingestion`: Módulo de ingesta que procesa los datos iniciales.
  - `ms-anomaly-detection`: Módulo de detección de anomalías que analiza los datos para identificar patrones anormales.
  - `ms-patient-record`: Módulo de registro de pacientes que almacena la información procesada.

- **Infraestructura de dispositivos**:
  - `cloud`: Servidor en la nube con alta capacidad de procesamiento.
  - `hospitalServer`: Servidor del hospital con capacidad media.
  - `homeGateway`: Dispositivo gateway en el hogar del paciente con capacidad limitada.
  - `sensors`: Sensores que generan datos de salud.

### Características específicas

- **EHealth.java**:
  - Permite seleccionar entre despliegue centralizado o distribuido mediante la variable `stage`.
  - Utiliza `MicroservicesController` para la gestión de microservicios.

- **EHealthCentralized.java**:
  - Implementa un enfoque centralizado donde todos los microservicios se ejecutan en la nube.
  - Utiliza `ModulePlacementMapping` para la asignación de módulos.

- **EHealthDistributed.java**:
  - Implementa un enfoque distribuido donde los microservicios se distribuyen en diferentes niveles.
  - Asigna explícitamente cada microservicio a un dispositivo específico en la jerarquía.

## Explicación detallada

### Flujo de ejecución común

1. **Inicialización**:
   - Se inicializa el entorno de simulación CloudSim.
   - Se crea un broker para gestionar la aplicación.
   - Se define la aplicación con sus módulos y conexiones.

2. **Creación de dispositivos**:
   - Se crea la jerarquía de dispositivos: cloud → hospitalServer → homeGateway → sensores.
   - Se configuran las características de cada dispositivo (MIPS, RAM, ancho de banda, etc.).

3. **Configuración de la aplicación**:
   - Se definen los módulos de la aplicación.
   - Se establecen las conexiones entre módulos mediante AppEdge.
   - Se configuran los mapeos de tuplas para el flujo de datos.
   - Se define el bucle de la aplicación para monitorear la latencia.

4. **Ejecución de la simulación**:
   - Se inicia la simulación.
   - Se procesan los eventos.
   - Se detiene la simulación y se muestran los resultados.

### Diferencias clave en la implementación

#### EHealth.java
- **Entradas**: Configuración de la variable `stage` para seleccionar el tipo de despliegue.
- **Procesamiento**: 
  - Si `stage` es true, se utiliza un despliegue centralizado.
  - Si `stage` es false, se utiliza un despliegue distribuido.
- **Salidas**: Resultados de la simulación según el tipo de despliegue seleccionado.

#### EHealthCentralized.java
- **Entradas**: Configuración predefinida para un despliegue centralizado.
- **Procesamiento**: 
  - Todos los módulos se asignan a la nube mediante `moduleMapping.addModuleToDevice("módulo", "cloud")`.
  - Se utiliza `ModulePlacementMapping` para la asignación.
- **Salidas**: Resultados de la simulación con todos los módulos ejecutándose en la nube.

#### EHealthDistributed.java
- **Entradas**: Configuración predefinida para un despliegue distribuido.
- **Procesamiento**: 
  - Los módulos se distribuyen en diferentes niveles:
    - `client` y `ms-ingestion` en el gateway del hogar.
    - `ms-anomaly-detection` en el servidor del hospital.
    - `ms-patient-record` en la nube.
  - Se utiliza un mapa explícito `placedMicroservicesMap` para la asignación.
- **Salidas**: Resultados de la simulación con los módulos distribuidos en la jerarquía.

## Notas adicionales

### Consideraciones de rendimiento
- El despliegue centralizado puede ofrecer mayor potencia de procesamiento pero mayor latencia.
- El despliegue distribuido puede reducir la latencia al procesar datos más cerca de la fuente, pero con recursos más limitados.

### Mejores prácticas
- La variable `CLOUD` permite especificar si se utiliza la nube en la simulación.
- La configuración de `clusterLatency` afecta la comunicación entre dispositivos del mismo nivel.
- El número de sensores (`numSensors`) puede ajustarse para simular diferentes escenarios.

### Posibles mejoras
- Implementar mecanismos de tolerancia a fallos.
- Añadir más tipos de dispositivos y sensores para escenarios más complejos.
- Incorporar algoritmos de balanceo de carga entre dispositivos fog.

### Diferencias en la implementación de controladores
- **EHealth.java**: Utiliza `MicroservicesController` con diferentes estrategias de colocación.
- **EHealthCentralized.java**: Utiliza `Controller` con `ModulePlacementMapping`.
- **EHealthDistributed.java**: Utiliza `MicroservicesController` con asignación explícita de microservicios.

## Explicación en código (actualización)

- Se añadieron comentarios explicativos dentro de los archivos `EHealthCentralized.java` y `EHealthDistributed.java` para clarificar:
  - La estructura del flujo (inicialización, creación de dispositivos, definición de la aplicación y ejecución).
  - El objetivo y rol de cada método (`createFogDevices`, `createFogDevice`, `createApplication`).
  - Cómo se realiza la colocación de módulos en cloud (centralizado) o en distintos niveles (distribuido).

### Puntos clave comentados
- `main(...)`: orden de configuración y simulación.
- `createFogDevices(...)`: topología cloud → hospitalServer → homeGateway y sensores.
- `createFogDevice(...)`: recursos, ancho de banda y modelo energético.
- `createApplication(...)`: módulos, edges y tuple mapping.

## Guía reproducible por escenario

### Prerrequisitos
- `Java JDK 8+` instalado y configurado (`JAVA_HOME`).
- iFogSim y dependencias compiladas (proyecto importado en Eclipse/IntelliJ o build con Maven/Gradle si aplica).
- Ubicar las clases bajo el paquete `org.fog.test.perfeval` según este repositorio.

### Centralizado (EHealthCentralized.java)
- Abrir `Practica_3/Simulaciones/EHealthCentralized.java`.
- Revisar y, si es necesario, ajustar:
  - `numSensors`: número de sensores simulados.
  - Latencias `uplinkLatency` y asignaciones de módulos (todo en cloud).
- Ejecutar `main` de `EHealthCentralized` desde la IDE o CLI.
  - IDE: botón Run sobre la clase.
  - CLI: compilar con `javac` incluyendo classpath de iFogSim y ejecutar `java org.fog.test.perfeval.EHealthCentralized`.
- Observar la salida: inicio/fin de simulación y métricas/latencias si están habilitadas.

### Distribuido (EHealthDistributed.java)
- Abrir `Practica_3/Simulaciones/EHealthDistributed.java`.
- Revisar y ajustar si se requiere:
  - `numSensors` y `clusterLatency`.
  - La asignación de microservicios en `placedMicroservicesMap` por sensor:
    - `client` y `ms-ingestion` en `homeGateway`.
    - `ms-anomaly-detection` en `hospitalServer`.
    - `ms-patient-record` en `cloud`.
- Ejecutar `main` de `EHealthDistributed`.
- Observar la salida y comparar latencias frente al centralizado.

### Consejos de validación
- Ajustar `numSensors` para probar carga.
- Cambiar latencias de enlaces (`uplinkLatency`) para ver impacto.
- Verificar que los nombres de módulos en `addAppModule`, `addAppEdge` y `addTupleMapping` coincidan.

### Problemas comunes
- Classpath de iFogSim no configurado: añadir librerías al proyecto/IDE.
- Nombres de dispositivos no encontrados (por ejemplo `hospitalServer`): revisar creación en `createFogDevices`.
- Inconsistencias de nombres en tuplas: mantener `Client`, `Ingestion`, `AnomalyDetection`, `PatientRecord` tal como en ambos archivos.