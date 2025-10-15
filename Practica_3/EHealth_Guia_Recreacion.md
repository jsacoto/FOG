# Guía para recrear prácticas (1–7) en iFogSim

Esta guía resume los pasos para reproducir las simulaciones en las carpetas `Practica_1` a `Practica_7`. Adáptala según tu IDE y configuración local.

## Prerrequisitos comunes
- Java JDK 8+ instalado y `JAVA_HOME` configurado.
- Proyecto de iFogSim importado en tu IDE (Eclipse/IntelliJ) o compilado con Maven/Gradle si aplica.
- Dependencias del proyecto resueltas (librerías de CloudSim/iFogSim en el classpath).

## Pasos generales de ejecución
- Abrir la práctica correspondiente (`Practica_X`).
- Ubicar las clases de simulación, normalmente en el paquete `org.fog.test.perfeval` o dentro de `Simulaciones`.
- Revisar parámetros clave antes de ejecutar:
  - Número de sensores (`numSensors`).
  - Latencias de enlaces (`uplinkLatency`, `clusterLatency`).
  - Colocación de módulos (centralizado vs distribuido).
- Ejecutar el método `main(...)` de la clase de simulación.
- Verificar la salida en consola e iterar ajustes de parámetros si es necesario.

## Práctica 1
- Abrir `Practica_1`.
- Ejecutar la(s) clase(s) principal(es) bajo `Simulaciones` siguiendo los pasos generales.

## Práctica 2
- Abrir `Practica_2`.
- Revisar topología y módulos; ejecutar clase principal.

## Práctica 3 (EHealth)
- Centralizado: ejecutar `Simulaciones/EHealthCentralized.java`.
- Distribuido: ejecutar `Simulaciones/EHealthDistributed.java`.
- Ajustar `numSensors` y colocación de módulos según la comparación deseada.

## Práctica 4
- Abrir `Practica_4`.
- Ejecutar clase principal en `Simulaciones` y revisar métricas.

## Práctica 5
- Abrir `Practica_5`.
- Ajustar parámetros y ejecutar la clase principal.

## Práctica 6
- Abrir `Practica_6`.
- Ejecutar simulación y validar resultados.

## Práctica 7
- Abrir `Practica_7`.
- Ejecutar clase principal y comparar con prácticas anteriores.

## Consejos de validación
- Si la simulación no arranca, revisa el classpath de iFogSim.
- Mantén consistentes los nombres de módulos y tuplas.
- Usa diferentes valores de `numSensors` y latencias para analizar sensibilidad.

## Ejecución por línea de comandos (opcional)
- Compilar (ejemplo): `javac -cp "lib/*" path\a\las\clases\*.java`
- Ejecutar: `java -cp ".;lib/*" org.fog.test.perfeval.EHealthCentralized`