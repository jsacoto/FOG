package org.fog.test.perfeval;

import org.cloudbus.cloudsim.Host;
import org.cloudbus.cloudsim.Log;
import org.cloudbus.cloudsim.Pe;
import org.cloudbus.cloudsim.Storage;
import org.cloudbus.cloudsim.core.CloudSim;
import org.cloudbus.cloudsim.power.PowerHost;
import org.cloudbus.cloudsim.provisioners.RamProvisionerSimple;
import org.cloudbus.cloudsim.sdn.overbooking.BwProvisionerOverbooking;
import org.cloudbus.cloudsim.sdn.overbooking.PeProvisionerOverbooking;
import org.fog.application.AppEdge;
import org.fog.application.AppLoop;
import org.fog.application.Application;
import org.fog.application.selectivity.FractionalSelectivity;
import org.fog.application.AppModule;
import org.fog.entities.*;
import org.fog.placement.Controller;
import org.fog.placement.ModulePlacement;
import org.fog.policy.AppModuleAllocationPolicy;
import org.fog.scheduler.StreamOperatorScheduler;
import org.fog.utils.FogLinearPowerModel;
import org.fog.utils.FogUtils;
import org.fog.utils.TimeKeeper;
import org.fog.utils.distribution.DeterministicDistribution;

import java.util.*;

/**
 * Práctica 2: Colocación Basada en Recursos - Smart Surveillance
 * Compara políticas de colocación ingenua vs informada para análisis de video
 */
public class SmartSurveillance2 {

    static List<FogDevice> fogDevices = new ArrayList<>();
    static List<Sensor> sensors = new ArrayList<>();
    static List<Actuator> actuators = new ArrayList<>();

    // Configuración de topología
    static int numCameras = 10;
    static boolean CLOUD = true;

    // Métricas para comparación
    static Map<String, Double> scenarioMetrics = new HashMap<>();

    public static void main(String[] args) {
        Log.printLine("=== Práctica 2: Smart Surveillance - Colocación Basada en Recursos ===");

        try {
            // Ejecutar Escenario A (Política Ingenua)
            runScenario(false, "POLITICA_INGENUA");

            // Reset para segundo escenario
            resetSimulation();

            // Ejecutar Escenario B (Política Informada)
            runScenario(true, "POLITICA_INFORMADA");

            // Comparar resultados
            compareScenarios();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void runScenario(boolean useInformedPolicy, String scenarioName) throws Exception {
        Log.printLine("\n--- Ejecutando " + scenarioName + " ---");

        Log.disable();
        int numUser = 1;
        Calendar calendar = Calendar.getInstance();
        boolean traceFlag = false;

        CloudSim.init(numUser, calendar, traceFlag);

        String appId = "SmartSurveillance_" + scenarioName;
        FogBroker broker = new FogBroker("broker");

        // Crear aplicación de análisis de video
        Application application = createVideoAnalysisApplication(appId, broker.getId());
        application.setUserId(broker.getId());

        // Crear topología con recursos heterogéneos
        createHeterogeneousTopology(broker.getId(), appId);

        // Crear controller con política específica
        Controller controller = new Controller("surveillance-controller", fogDevices, sensors, actuators);

        // Seleccionar política de colocación
        ModulePlacement placementPolicy;
        if (useInformedPolicy) {
            placementPolicy = new InformedResourcePolicy(fogDevices, sensors, actuators, application);
        } else {
            placementPolicy = new NaiveLocationPolicy(fogDevices, sensors, actuators, application);
        }

        controller.submitApplication(application, placementPolicy);

        TimeKeeper.getInstance().setSimulationStartTime(Calendar.getInstance().getTimeInMillis());

        CloudSim.startSimulation();
        CloudSim.stopSimulation();

        Log.enable();
        printScenarioResults(scenarioName, placementPolicy);
    }

    /**
     * Crear aplicación de análisis de video para vigilancia inteligente
     */
    private static Application createVideoAnalysisApplication(String appId, int userId) {
        Application application = Application.createApplication(appId, userId);

        // Módulo principal: Video_Analysis (requiere CPU moderada)
        application.addAppModule("Video_Analysis", 300, 512, 200); // 300 MIPS, 512 MB RAM, 200 MB storage

        // Edges de la aplicación
        application.addAppEdge("CAMERA", "Video_Analysis", 2000, 500, "RAW_VIDEO", Tuple.UP, AppEdge.SENSOR);
        application.addAppEdge("Video_Analysis", "ALERT_DISPLAY", 100, 100, "MOTION_ALERT", Tuple.DOWN, AppEdge.ACTUATOR);

        // Mapeo de tuplas
        application.addTupleMapping("Video_Analysis", "RAW_VIDEO", "MOTION_ALERT", new FractionalSelectivity(0.1));

        // Loop de aplicación para medir latencia
        AppLoop loop = new AppLoop(Arrays.asList("Video_Analysis"));
        application.setLoops(Collections.singletonList(loop));

        return application;
    }

    /**
     * Crear topología con recursos heterogéneos
     */
    private static void createHeterogeneousTopology(int userId, String appId) {
        // Cloud
        FogDevice cloud = createFogDevice("cloud", 44800, 40000, 100, 10000, 0, 0.01, 16*103, 16*83.25);
        cloud.setParentId(-1);
        fogDevices.add(cloud);

        // Fog-A (Potente): Alta capacidad computacional
        FogDevice fogA = createFogDevice("Fog-A", 6000, 8000, 10000, 10000, 1, 0.0, 107.339, 83.4333);
        fogA.setParentId(cloud.getId());
        fogA.setUplinkLatency(40); // Más lejos geográficamente
        fogDevices.add(fogA);

        // Fog-B (Medio): Capacidad media
        FogDevice fogB = createFogDevice("Fog-B", 4000, 4000, 5000, 5000, 1, 0.0, 87.53, 82.44);
        fogB.setParentId(cloud.getId());
        fogB.setUplinkLatency(80); // Distancia media
        fogDevices.add(fogB);

        // Fog-C (Limitado): Baja capacidad computacional
        FogDevice fogC = createFogDevice("Fog-C", 2000, 2000, 2000, 2000, 1, 0.0, 67.42, 63.33);
        fogC.setParentId(cloud.getId());
        fogC.setUplinkLatency(120); // Más cerca geográficamente
        fogDevices.add(fogC);

        // Crear cámaras IP (sensores) - distribuidas entre nodos fog
        for (int i = 0; i < numCameras; i++) {
            // Distribuir cámaras entre los 3 nodos fog
            FogDevice parentNode;
            if (i < 4) parentNode = fogA;
            else if (i < 7) parentNode = fogB;
            else parentNode = fogC;

            Sensor camera = new Sensor("camera-" + i, "CAMERA", userId, appId,
                    new DeterministicDistribution(5000)); // 5 segundos entre frames
            camera.setGatewayDeviceId(parentNode.getId());
            camera.setLatency(2.0);
            sensors.add(camera);

            // Actuador para alertas
            Actuator alertDisplay = new Actuator("alert-" + i, userId, appId, "ALERT_DISPLAY");
            alertDisplay.setGatewayDeviceId(parentNode.getId());
            alertDisplay.setLatency(1.0);
            actuators.add(alertDisplay);
        }

        Log.printLine("Topología creada: " + fogDevices.size() + " fog devices, " +
                sensors.size() + " sensores, " + actuators.size() + " actuadores");
    }

    private static FogDevice createFogDevice(String nodeName, long mips, int ram, long upBw,
                                             long downBw, int level, double ratePerMips, double busyPower, double idlePower) {

        List<Pe> peList = new ArrayList<Pe>();
        peList.add(new Pe(0, new PeProvisionerOverbooking(mips)));

        int hostId = FogUtils.generateEntityId();
        long storage = 1000000;
        int bw = 10000;

        PowerHost host = new PowerHost(
                hostId,
                new RamProvisionerSimple(ram),
                new BwProvisionerOverbooking(bw),
                storage,
                peList,
                new StreamOperatorScheduler(peList),
                new FogLinearPowerModel(busyPower, idlePower)
        );

        List<Host> hostList = new ArrayList<Host>();
        hostList.add(host);

        String arch = "x86";
        String os = "Linux";
        String vmm = "Xen";
        double time_zone = 10.0;
        double cost = 3.0;
        double costPerMem = 0.05;
        double costPerStorage = 0.001;
        double costPerBw = 0.0;
        LinkedList<Storage> storageList = new LinkedList<Storage>();

        FogDeviceCharacteristics characteristics = new FogDeviceCharacteristics(
                arch, os, vmm, host, time_zone, cost, costPerMem, costPerStorage, costPerBw);

        FogDevice fogdevice = null;
        try {
            fogdevice = new FogDevice(nodeName, characteristics,
                    new AppModuleAllocationPolicy(hostList), storageList, 10, upBw, downBw, 0, ratePerMips);
        } catch (Exception e) {
            e.printStackTrace();
        }

        fogdevice.setLevel(level);
        return fogdevice;
    }

    /**
     * Política Ingenua: Colocación basada únicamente en proximidad geográfica
     */
    static class NaiveLocationPolicy extends ModulePlacement {
        private List<Sensor> sensors;
        private List<Actuator> actuators;

        public NaiveLocationPolicy(List<FogDevice> fogDevices, List<Sensor> sensors,
                                   List<Actuator> actuators, Application application) {
            this.setFogDevices(fogDevices);
            this.setApplication(application);
            this.sensors = sensors;
            this.actuators = actuators;
            this.setModuleToDeviceMap(new HashMap<>());
            this.setDeviceToModuleMap(new HashMap<>());
            this.setModuleInstanceCountMap(new HashMap<>());

            for(FogDevice device : getFogDevices()) {
                getModuleInstanceCountMap().put(device.getId(), new HashMap<>());
            }

            mapModules();
        }

        @Override
        protected void mapModules() {
            Log.printLine("=== POLÍTICA INGENUA: Colocación por proximidad geográfica ===");

            // Ordenar nodos fog por latencia (proximidad geográfica)
            List<FogDevice> fogNodes = new ArrayList<>();
            for (FogDevice device : getFogDevices()) {
                if (device.getName().startsWith("Fog-")) {
                    fogNodes.add(device);
                }
            }

            // Ordenar por latencia ascendente (más cercano primero)
            fogNodes.sort(Comparator.comparingDouble(FogDevice::getUplinkLatency));

            Log.printLine("Orden de proximidad geográfica:");
            for (FogDevice device : fogNodes) {
                Log.printLine("  " + device.getName() + " - Latencia: " + device.getUplinkLatency() +
                        "ms, Capacidad: " + device.getHost().getTotalMips() + " MIPS");
            }

            // Colocar módulo Video_Analysis en el nodo más cercano (Fog-C)
            AppModule videoModule = getApplication().getModuleByName("Video_Analysis");
            if (videoModule != null && !fogNodes.isEmpty()) {
                FogDevice closestNode = fogNodes.get(0); // El más cercano (menor latencia)

                Log.printLine("Colocando Video_Analysis en " + closestNode.getName() +
                        " (nodo más cercano - " + closestNode.getUplinkLatency() + "ms)");

                createModuleInstanceOnDevice(videoModule, closestNode);

                // Estadísticas para comparación
                double cpuUtilization = (videoModule.getMips() * numCameras * 0.1) / closestNode.getHost().getTotalMips();
                Log.printLine("Utilización estimada de CPU en " + closestNode.getName() + ": " +
                        String.format("%.2f", cpuUtilization * 100) + "%");
            }
        }
    }

    /**
     * Política Informada: Colocación basada en carga actual de CPU
     */
    static class InformedResourcePolicy extends ModulePlacement {
        private List<Sensor> sensors;
        private List<Actuator> actuators;

        public InformedResourcePolicy(List<FogDevice> fogDevices, List<Sensor> sensors,
                                      List<Actuator> actuators, Application application) {
            this.setFogDevices(fogDevices);
            this.setApplication(application);
            this.sensors = sensors;
            this.actuators = actuators;
            this.setModuleToDeviceMap(new HashMap<>());
            this.setDeviceToModuleMap(new HashMap<>());
            this.setModuleInstanceCountMap(new HashMap<>());

            for(FogDevice device : getFogDevices()) {
                getModuleInstanceCountMap().put(device.getId(), new HashMap<>());
            }

            mapModules();
        }

        @Override
        protected void mapModules() {
            Log.printLine("=== POLÍTICA INFORMADA: Colocación basada en recursos disponibles ===");

            // Obtener nodos fog disponibles
            List<FogDevice> fogNodes = new ArrayList<>();
            for (FogDevice device : getFogDevices()) {
                if (device.getName().startsWith("Fog-")) {
                    fogNodes.add(device);
                }
            }

            // Calcular carga estimada por nodo
            Map<FogDevice, ResourceInfo> resourceMap = new HashMap<>();

            for (FogDevice device : fogNodes) {
                int camerasAssigned = 0;
                // Contar cámaras asignadas a este nodo
                for (Sensor sensor : sensors) {
                    if (sensor.getGatewayDeviceId() == device.getId()) {
                        camerasAssigned++;
                    }
                }

                // Estimar carga: cada cámara genera trabajo para Video_Analysis
                double estimatedLoad = camerasAssigned * 300 * 0.1; // 300 MIPS por módulo * selectividad
                double currentUtilization = estimatedLoad / device.getHost().getTotalMips();

                resourceMap.put(device, new ResourceInfo(device.getHost().getTotalMips(),
                        estimatedLoad, currentUtilization));

                Log.printLine(device.getName() + " - Capacidad: " + device.getHost().getTotalMips() +
                        " MIPS, Cámaras: " + camerasAssigned +
                        ", Carga estimada: " + String.format("%.0f", estimatedLoad) + " MIPS" +
                        ", Utilización: " + String.format("%.2f", currentUtilization * 100) + "%");
            }

            // Seleccionar nodo con menor utilización de CPU
            FogDevice bestNode = fogNodes.stream()
                    .min(Comparator.comparingDouble(device -> resourceMap.get(device).utilization))
                    .orElse(null);

            if (bestNode != null) {
                AppModule videoModule = getApplication().getModuleByName("Video_Analysis");
                if (videoModule != null) {
                    Log.printLine("Colocando Video_Analysis en " + bestNode.getName() +
                            " (menor utilización: " +
                            String.format("%.2f", resourceMap.get(bestNode).utilization * 100) + "%)");

                    createModuleInstanceOnDevice(videoModule, bestNode);
                }
            }
        }

        /**
         * Clase auxiliar para información de recursos
         */
        private static class ResourceInfo {
            double totalCapacity;
            double currentLoad;
            double utilization;

            ResourceInfo(double totalCapacity, double currentLoad, double utilization) {
                this.totalCapacity = totalCapacity;
                this.currentLoad = currentLoad;
                this.utilization = utilization;
            }
        }
    }

    private static void printScenarioResults(String scenarioName, ModulePlacement policy) {
        Log.printLine("\n=== RESULTADOS " + scenarioName + " ===");

        // Calcular métricas
        double totalLatency = 0.0;
        double totalEnergyConsumption = 0.0;
        double totalCpuUtilization = 0.0;
        int activeNodes = 0;

        for (FogDevice device : fogDevices) {
            if (device.getName().startsWith("Fog-")) {
                double energyConsumption = device.getEnergyConsumption();
                totalEnergyConsumption += energyConsumption;

                // Simular utilización de CPU basada en si tiene módulos
                boolean hasModules = policy.getDeviceToModuleMap().containsKey(device.getId()) &&
                        !policy.getDeviceToModuleMap().get(device.getId()).isEmpty();

                if (hasModules) {
                    activeNodes++;
                    // Estimar utilización basada en número de cámaras conectadas
                    int camerasConnected = 0;
                    for (Sensor sensor : sensors) {
                        if (sensor.getGatewayDeviceId() == device.getId()) {
                            camerasConnected++;
                        }
                    }
                    double utilization = (camerasConnected * 300 * 0.1) / device.getHost().getTotalMips();
                    totalCpuUtilization += utilization;

                    Log.printLine(device.getName() + ":");
                    Log.printLine("  - Tiene módulos: SÍ");
                    Log.printLine("  - Cámaras conectadas: " + camerasConnected);
                    Log.printLine("  - Utilización CPU estimada: " + String.format("%.2f", utilization * 100) + "%");
                    Log.printLine("  - Consumo energético: " + String.format("%.2f", energyConsumption) + " W");
                    Log.printLine("  - Latencia uplink: " + device.getUplinkLatency() + " ms");

                    totalLatency += device.getUplinkLatency();
                } else {
                    Log.printLine(device.getName() + ":");
                    Log.printLine("  - Tiene módulos: NO");
                    Log.printLine("  - Utilización CPU: 0%");
                }
            }
        }

        // Calcular promedios
        double avgLatency = activeNodes > 0 ? totalLatency / activeNodes : 0;
        double avgCpuUtilization = activeNodes > 0 ? (totalCpuUtilization / activeNodes) * 100 : 0;

        Log.printLine("\n--- MÉTRICAS CONSOLIDADAS ---");
        Log.printLine("Nodos fog activos: " + activeNodes + "/3");
        Log.printLine("Latencia promedio: " + String.format("%.2f", avgLatency) + " ms");
        Log.printLine("Utilización promedio de CPU: " + String.format("%.2f", avgCpuUtilization) + "%");
        Log.printLine("Consumo energético total: " + String.format("%.2f", totalEnergyConsumption) + " W");

        // Guardar métricas para comparación
        scenarioMetrics.put(scenarioName + "_latency", avgLatency);
        scenarioMetrics.put(scenarioName + "_cpu", avgCpuUtilization);
        scenarioMetrics.put(scenarioName + "_energy", totalEnergyConsumption);
        scenarioMetrics.put(scenarioName + "_nodes", (double) activeNodes);

        // Evaluar tasa de descarte (simplificada)
        double discardRate = 0.0;
        if (avgCpuUtilization > 90) {
            discardRate = (avgCpuUtilization - 90) / 10 * 0.1; // 10% por cada 10% de sobrecarga
        }
        Log.printLine("Tasa de descarte estimada: " + String.format("%.2f", discardRate * 100) + "%");
        scenarioMetrics.put(scenarioName + "_discard", discardRate);
    }

    private static void compareScenarios() {
        Log.printLine("\n=== COMPARACIÓN DE ESCENARIOS ===");
        Log.printLine("────────────────────────────────────────────────────────");

        double naiveLatency = scenarioMetrics.get("POLITICA_INGENUA_latency");
        double informedLatency = scenarioMetrics.get("POLITICA_INFORMADA_latency");
        double naiveCpu = scenarioMetrics.get("POLITICA_INGENUA_cpu");
        double informedCpu = scenarioMetrics.get("POLITICA_INFORMADA_cpu");
        double naiveEnergy = scenarioMetrics.get("POLITICA_INGENUA_energy");
        double informedEnergy = scenarioMetrics.get("POLITICA_INFORMADA_energy");
        double naiveDiscard = scenarioMetrics.get("POLITICA_INGENUA_discard");
        double informedDiscard = scenarioMetrics.get("POLITICA_INFORMADA_discard");

        Log.printLine("MÉTRICA                 | INGENUA    | INFORMADA  | MEJORA");
        Log.printLine("────────────────────────────────────────────────────────");
        Log.printLine(String.format("Latencia (ms)           | %8.2f   | %8.2f   | %s%.1f%%",
                naiveLatency, informedLatency,
                informedLatency < naiveLatency ? "+" : "",
                ((naiveLatency - informedLatency) / naiveLatency) * 100));
        Log.printLine(String.format("Utilización CPU (%%)     | %8.2f   | %8.2f   | %s%.1f%%",
                naiveCpu, informedCpu,
                informedCpu < naiveCpu ? "+" : "",
                ((naiveCpu - informedCpu) / Math.max(naiveCpu, 0.01)) * 100));
        Log.printLine(String.format("Consumo Energía (W)     | %8.2f   | %8.2f   | %s%.1f%%",
                naiveEnergy, informedEnergy,
                informedEnergy < naiveEnergy ? "+" : "",
                ((naiveEnergy - informedEnergy) / naiveEnergy) * 100));
        Log.printLine(String.format("Tasa Descarte (%%)       | %8.2f   | %8.2f   | %s%.1f%%",
                naiveDiscard * 100, informedDiscard * 100,
                informedDiscard < naiveDiscard ? "+" : "",
                ((naiveDiscard - informedDiscard) / Math.max(naiveDiscard, 0.01)) * 100));

        Log.printLine("────────────────────────────────────────────────────────");

        // Análisis cualitativo
        Log.printLine("\n=== ANÁLISIS CUALITATIVO ===");

        Log.printLine("\n🔴 POLÍTICA INGENUA (Proximidad Geográfica):");
        Log.printLine("• Ventajas:");
        Log.printLine("  - Simplicidad de implementación");
        Log.printLine("  - Latencia de red mínima");
        Log.printLine("  - No requiere monitoreo de recursos");
        Log.printLine("• Desventajas:");
        Log.printLine("  - Puede sobrecargar nodos con recursos limitados");
        Log.printLine("  - No considera capacidad computacional");
        Log.printLine("  - Mayor riesgo de degradación de rendimiento");

        Log.printLine("\n🟢 POLÍTICA INFORMADA (Basada en Recursos):");
        Log.printLine("• Ventajas:");
        Log.printLine("  - Mejor distribución de carga computacional");
        Log.printLine("  - Evita sobrecarga de nodos limitados");
        Log.printLine("  - Optimiza utilización de recursos disponibles");
        Log.printLine("• Desventajas:");
        Log.printLine("  - Mayor complejidad de implementación");
        Log.printLine("  - Requiere monitoreo continuo de recursos");
        Log.printLine("  - Posible mayor latencia de red");

        Log.printLine("\n=== CONCLUSIONES ===");
        if (informedCpu < naiveCpu && informedDiscard < naiveDiscard) {
            Log.printLine("✅ La política informada demuestra MEJOR rendimiento:");
            Log.printLine("   - Menor utilización de CPU");
            Log.printLine("   - Menor tasa de descarte de tareas");
            Log.printLine("   - Mejor distribución de recursos");
        } else {
            Log.printLine("⚠️  Los resultados muestran trade-offs entre las políticas");
        }

        Log.printLine("\n📊 RECOMENDACIÓN:");
        Log.printLine("Para sistemas de vigilancia inteligente con cargas variables,");
        Log.printLine("se recomienda la política informada para evitar cuellos de");
        Log.printLine("botella computacionales, especialmente en despliegues a gran escala.");
    }

    private static void resetSimulation() {
        fogDevices.clear();
        sensors.clear();
        actuators.clear();
    }
}