# Guía de uso: Ejemplo de Riego Inteligente

Este ejemplo simula un sistema de riego inteligente usando iFogSim2, modelando sensores, actuadores y módulos de procesamiento en una arquitectura Fog/Edge.

## ¿Qué hace el ejemplo?
El sistema simula varios campos agrícolas, cada uno equipado con sensores de humedad y luz solar, y actuadores de riego. Los datos de los sensores se procesan en dispositivos Fog, donde se decide si activar el riego.

## Estructura general
- **Sensores:** Capturan datos de humedad y luz solar.
- **Actuadores:** Ejecutan la acción de riego.
- **Fog Devices:** Procesan los datos y toman decisiones.
- **Cloud:** (Opcional) Puede registrar eventos de riego.

## Variables principales del código
```java
static List<FogDevice> fogDevices = new ArrayList<>();
static List<Sensor> sensors = new ArrayList<>();
static List<Actuator> actuators = new ArrayList<>();
static int numOfCamps = 4;
static int numOfSensorsandActuatos = 3;
private static boolean CLOUD = false;
```
- **fogDevices:** Lista de dispositivos Fog creados.
- **sensors:** Lista de sensores (humedad y luz solar).
- **actuators:** Lista de actuadores de riego.
- **numOfCamps:** Número de campos simulados.
- **numOfSensorsandActuatos:** Sensores y actuadores por campo.
- **CLOUD:** Si es `true`, parte del procesamiento se hace en la nube.

## Módulos de la aplicación
```java
application.addAppModule("data_preprocessor", 10);
application.addAppModule("decision_maker", 10);
// cloud_logger es opcional
```
1. **data_preprocessor**
   - Recibe datos de sensores (humedad y luz solar).
   - Realiza un preprocesamiento básico.
   - Envía los datos procesados al siguiente módulo.

2. **decision_maker**
   - Recibe datos procesados.
   - Decide si se debe activar el riego.
   - Envía la orden al actuador de riego.
   - Puede enviar eventos al módulo de registro en la nube.

3. **cloud_logger** (opcional)
   - Recibe eventos de riego para registro en la nube.

## Ejemplo de creación de sensores y actuadores
```java
Sensor sensorLuzSolar = addSensors(sensorLuzSolarId, userId, appId, router.getId(),"LUZ_SOLAR");
Sensor sensorHumedad = addSensors(sensorHumedadId, userId, appId, router.getId(),"HUMEDAD");
Actuator actuadorDeRiego = addActuators(actuatorId, userId, appId, router.getId());
```
- **addSensors:** Crea sensores de tipo humedad o luz solar.
- **addActuators:** Crea actuadores de riego.

## Flujo de datos
```java
application.addAppEdge("HUMEDAD", "data_preprocessor", 300, 1000, "HUMEDAD", Tuple.UP, AppEdge.SENSOR);
application.addAppEdge("LUZ_SOLAR", "data_preprocessor", 300, 1000, "LUZ_SOLAR", Tuple.UP, AppEdge.SENSOR);
application.addAppEdge("data_preprocessor", "decision_maker", 500, 2000, "DATOS_PROCESADOS", Tuple.UP, AppEdge.MODULE);
application.addAppEdge("decision_maker", "RIEGO", 100, 50, 100, "RIEGO", Tuple.DOWN, AppEdge.ACTUATOR);
application.addAppEdge("decision_maker", "cloud_logger", 100, 500, "EVENTO_RIEGO", Tuple.UP, AppEdge.MODULE);
```
1. **Sensores** → `data_preprocessor`
2. `data_preprocessor` → `decision_maker`
3. `decision_maker` → **Actuador de riego** (y opcionalmente a `cloud_logger`)

## ¿Cómo ejecutar la simulación?
1. Asegúrate de tener configurado iFogSim2 y sus dependencias.
2. Abre el archivo `RiegoInteligente.java` en tu IDE.
3. Ejecuta la clase `RiegoInteligente` como una aplicación Java.
4. Observa en la consola la creación de dispositivos, módulos y el flujo de la simulación.

## Métodos clave en el código
- **createFogDevices:**
  ```java
  private static void createFogDevices(int userId, String appId) {
      FogDevice cloud = createFogDevice(...);
      for(int i=0;i<numOfCamps;i++){
          addCamp(i+"", userId, appId, cloud.getId());
      }
  }
  ```
  Crea la jerarquía de dispositivos Fog y sensores/actuadores.

- **createApplication:**
  ```java
  private static Application createApplication(String appId, int userId){
      Application application = Application.createApplication(appId, userId);
      // ...definición de módulos y edges...
      return application;
  }
  ```
  Define los módulos, edges y mapeos de la aplicación.

- **addCamp, addSensors, addActuators:** Métodos auxiliares para crear la topología.

---

Este ejemplo es ideal para entender cómo modelar aplicaciones IoT/Fog en iFogSim2, desde la captura de datos hasta la acción física (riego) y el registro en la nube. Ahora, con los fragmentos de código, puedes identificar fácilmente cómo se configuran y utilizan las variables y métodos principales.