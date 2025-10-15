# Practica 1: Fundamentos - El Valor de la Niebla

En esta practica se realizara un ejemplo de Smart Home para cuantificar la ventaja fundamental de latencia que ofrece Fog Computing para esto se creara dos topologias una con fog y otra sin para hacer la comparacion.
La topologia contara con lo siguiente:

1. Cloud (alta latencia, 100 ms)
2. Fog Node ( gateway dek hogar, baja latencia, 5 ms)
3. Sensor ( detecor de presencia)
4. Actuador (luz inteligente)

## Diagrama

![Diagrama1](../Practica_1/Imgs_Practica_1/diagramaPractica1.png)

## Resultados


| Métrica                                | Escenario A (Cloud-Only) | Escenario B (Fog-Enabled) |
|----------------------------------------|---------------------------|----------------------------|
| Tiempo total de ejecución              | 106 s                     | 134 s                      |
| Latencia del bucle de aplicación       | 105.20 ms                 | 5.10 ms                    |
| Tiempo CPU en el sensor                | 5.00 ms                   | 0.46 ms                    |
| Energía consumida - Cloud              | 3,244,584.26 mWs          | 2,664,000.00 mWs           |
| Energía consumida - Gateway            | 166,866.60 mWs            | 172,131.32 mWs             |
| Costo de ejecución en Cloud            | 8,231,068.00 USD          | 0.00 USD                   |
| Uso de red WAN                         | 23,350.00 bytes           | 0.00 bytes                 |



## Conclusion

## Guía reproducible

### Prerrequisitos
- `Java JDK 8+` instalado y `JAVA_HOME` configurado.
- iFogSim importado en tu IDE (Eclipse/IntelliJ) o compilado con Maven/Gradle.
- Classpath configurado con librerías de CloudSim/iFogSim.

### Pasos de ejecución
- Abrir `Practica_1/Simulaciones/SmartHome.java`.
- Revisar parámetros clave (por ejemplo `numSensors`, latencias de enlaces y colocación).
- Ejecutar `SmartHome.main()` desde la IDE o CLI:
  - IDE: botón Run sobre la clase.
  - CLI: `javac -cp "lib/*" Practica_1\Simulaciones\SmartHome.java` y `java -cp ".;lib/*" org.fog.test.perfeval.SmartHome`.

### Consejos de validación
- Ajustar `numSensors` para probar diferentes cargas.
- Modificar latencias (`uplinkLatency`) para observar el impacto en la respuesta.
- Verificar consistencia de nombres de módulos y tuplas si corresponden.

### Problemas comunes
- Classpath no configurado: añadir librerías de iFogSim/CloudSim al proyecto.
- Dispositivo no encontrado en topología: revisar la creación en `createFogDevices`.
- Nombres de tuplas inconsistentes: mantener los nombres definidos en `addTupleMapping`.
