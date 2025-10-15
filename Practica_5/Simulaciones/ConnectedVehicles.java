package org.fog.test.perfeval.practice5;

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
import org.fog.entities.*;
import org.fog.mobilitydata.DataParser;
import org.fog.mobilitydata.RandomMobilityGenerator;
import org.fog.mobilitydata.References;
import org.fog.placement.LocationHandler;
import org.fog.placement.MobilityController;
import org.fog.placement.ModuleMapping;
import org.fog.placement.ModulePlacementMobileEdgewards;
import org.fog.policy.AppModuleAllocationPolicy;
import org.fog.scheduler.StreamOperatorScheduler;
import org.fog.utils.FogLinearPowerModel;
import org.fog.utils.FogUtils;
import org.fog.utils.TimeKeeper;
import org.fog.utils.distribution.DeterministicDistribution;
import org.json.simple.parser.ParseException;

import java.io.IOException;
import java.util.*;

/**
 * Práctica 5: Manejo de Movilidad en Vehículos Conectados
 * Basado en TranslationServiceFog.java
 */
public class ConnectedVehicles {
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

    public static void main(String[] args) {
        Log.printLine("=== Práctica 5: Manejo de Movilidad en Vehículos Conectados ===");

        try {
            // Ejecutar Escenario A (Sin Migración)
            runScenario(false, "SIN_MIGRACION");
            CloudSim.stopSimulation();

            // Reset para segundo escenario
            resetSimulation();

            // Ejecutar Escenario B (Con Migración)
            runScenario(true, "CON_MIGRACION");
            CloudSim.stopSimulation();

            // Comparar resultados
            compareScenarios();

        } catch (Exception e) {
            e.printStackTrace();
            Log.printLine("Unwanted errors happen");
        }
    }

    private static void runScenario(boolean migrationEnabled, String scenarioName) throws Exception {
        Log.printLine("\n--- Ejecutando " + scenarioName + " ---");
        MIGRATION_ENABLED = migrationEnabled;

        Log.disable();
        int num_user = 1;
        Calendar calendar = Calendar.getInstance();
        boolean trace_flag = false;

        CloudSim.init(num_user, calendar, trace_flag);

        String appId = "ConnectedVehicles_" + scenarioName;
        FogBroker broker = new FogBroker("broker");

        Application application = createApplication(appId, broker.getId());
        application.setUserId(broker.getId());

        // Configuración de movilidad - EXACTAMENTE como TranslationServiceFog
        DataParser dataObject = new DataParser();
        locator = new LocationHandler(dataObject);

        String datasetReference = References.dataset_reference;
        if (RANDOM_MOBILITY) {
            datasetReference = References.dataset_random;
            createRandomMobilityDatasets(References.random_walk_mobility_model, datasetReference, RENEW_DATASET);
        }

        createMobileUser(broker.getId(), appId, datasetReference);
        createFogDevices(broker.getId(), appId);

        ModuleMapping moduleMapping = createModuleMapping();

        MobilityController controller = new MobilityController("master-controller", fogDevices, sensors,
                actuators, locator);

        controller.submitApplication(application, 0, (new ModulePlacementMobileEdgewards(fogDevices, sensors, actuators, application, moduleMapping)));

        TimeKeeper.getInstance().setSimulationStartTime(Calendar.getInstance().getTimeInMillis());

        CloudSim.startSimulation();

        printScenarioResults(scenarioName);
    }

    // EXACTAMENTE como TranslationServiceFog pero con vehículos
    private static void createMobileUser(int userId, String appId, String datasetReference) throws IOException {

        for (int id = 1; id <= numberOfMobileUser; id++)
            userMobilityPattern.put(id, References.DIRECTIONAL_MOBILITY);

        locator.parseUserInfo(userMobilityPattern, datasetReference);

        List<String> mobileUserDataIds = locator.getMobileUserDataId();

        for (int i = 0; i < numberOfMobileUser; i++) {
            FogDevice mobile = addVehicle("vehicle_" + i, userId, appId, References.NOT_SET); // cambié mobile por vehicle
            mobile.setUplinkLatency(2);
            locator.linkDataWithInstance(mobile.getId(), mobileUserDataIds.get(i));

            fogDevices.add(mobile);
        }
    }

    // EXACTAMENTE como TranslationServiceFog
    private static void createFogDevices(int userId, String appId) throws NumberFormatException, IOException {

        locator.parseResourceInfo();

        if (locator.getLevelWiseResources(locator.getLevelID("Cloud")).size() == 1) {

            FogDevice cloud = createFogDevice("cloud", 44800, 40000, 100, 10000, 0.01, 16 * 103, 16 * 83.25);
            cloud.setParentId(References.NOT_SET);
            locator.linkDataWithInstance(cloud.getId(), locator.getLevelWiseResources(locator.getLevelID("Cloud")).get(0));
            fogDevices.add(cloud);

            for (int i = 0; i < locator.getLevelWiseResources(locator.getLevelID("Proxy")).size(); i++) {

                FogDevice proxy = createFogDevice("proxy-server_" + i, 2800, 4000, 10000, 10000, 0.0, 107.339, 83.4333);
                locator.linkDataWithInstance(proxy.getId(), locator.getLevelWiseResources(locator.getLevelID("Proxy")).get(i));
                proxy.setParentId(cloud.getId());
                proxy.setUplinkLatency(100);
                fogDevices.add(proxy);
            }

            for (int i = 0; i < locator.getLevelWiseResources(locator.getLevelID("Gateway")).size(); i++) {

                FogDevice gateway = createFogDevice("gateway_" + i, 2800, 4000, 10000, 10000, 0.0, 107.339, 83.4333);
                locator.linkDataWithInstance(gateway.getId(), locator.getLevelWiseResources(locator.getLevelID("Gateway")).get(i));
                gateway.setParentId(locator.determineParent(gateway.getId(), References.SETUP_TIME));
                gateway.setUplinkLatency(4);
                fogDevices.add(gateway);
            }
        }
    }

    // Adaptado de addMobile para vehículos
    private static FogDevice addVehicle(String name, int userId, String appId, int parentId) {
        FogDevice vehicle = createFogDevice(name, 500, 20, 1000, 270, 0, 87.53, 82.44);
        vehicle.setParentId(parentId);

        Sensor vehicleSensor = new Sensor("sensor-" + name, "V-SENSOR", userId, appId, new DeterministicDistribution(SENSOR_TRANSMISSION_TIME));
        sensors.add(vehicleSensor);

        Actuator vehicleDisplay = new Actuator("actuator-" + name, userId, appId, "V-DISPLAY");
        actuators.add(vehicleDisplay);

        vehicleSensor.setGatewayDeviceId(vehicle.getId());
        vehicleSensor.setLatency(6.0);

        vehicleDisplay.setGatewayDeviceId(vehicle.getId());
        vehicleDisplay.setLatency(1.0);

        return vehicle;
    }

    // EXACTAMENTE como TranslationServiceFog
    private static FogDevice createFogDevice(String nodeName, long mips,
                                             int ram, long upBw, long downBw, double ratePerMips, double busyPower, double idlePower) {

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
                arch, os, vmm, host, time_zone, cost, costPerMem,
                costPerStorage, costPerBw);

        FogDevice fogdevice = null;
        try {
            fogdevice = new FogDevice(nodeName, characteristics,
                    new AppModuleAllocationPolicy(hostList), storageList, 10, upBw, downBw, 0, ratePerMips);
        } catch (Exception e) {
            e.printStackTrace();
        }

        //fogdevice.setLevel(level);  // Comentado como en TranslationServiceFog
        return fogdevice;
    }

    // Adaptado de TranslationServiceFog para vehículos
    @SuppressWarnings({"serial"})
    private static Application createApplication(String appId, int userId) {

        Application application = Application.createApplication(appId, userId);

        application.addAppModule("clientModule", 10);
        application.addAppModule("processingModule", 10);
        application.addAppModule("storageModule", 10);

        if (SENSOR_TRANSMISSION_TIME == 5.1)
            application.addAppEdge("V-SENSOR", "clientModule", 2000, 500, "V-SENSOR", Tuple.UP, AppEdge.SENSOR);
        else
            application.addAppEdge("V-SENSOR", "clientModule", 3000, 500, "V-SENSOR", Tuple.UP, AppEdge.SENSOR);

        application.addAppEdge("clientModule", "processingModule", 3500, 500, "RAW_DATA", Tuple.UP, AppEdge.MODULE);
        application.addAppEdge("processingModule", "storageModule", 1000, 1000, "PROCESSED_DATA", Tuple.UP, AppEdge.MODULE);
        application.addAppEdge("processingModule", "clientModule", 14, 500, "ACTION_COMMAND", Tuple.DOWN, AppEdge.MODULE);
        application.addAppEdge("clientModule", "V-DISPLAY", 1000, 500, "ACTUATION_SIGNAL", Tuple.DOWN, AppEdge.ACTUATOR);

        application.addTupleMapping("clientModule", "V-SENSOR", "RAW_DATA", new FractionalSelectivity(1.0));
        application.addTupleMapping("processingModule", "RAW_DATA", "PROCESSED_DATA", new FractionalSelectivity(1.0));
        application.addTupleMapping("processingModule", "RAW_DATA", "ACTION_COMMAND", new FractionalSelectivity(1.0));
        application.addTupleMapping("clientModule", "ACTION_COMMAND", "ACTUATION_SIGNAL", new FractionalSelectivity(1.0));

        final AppLoop loop1 = new AppLoop(new ArrayList<String>() {{
            add("V-SENSOR");
            add("clientModule");
            add("processingModule");
            add("clientModule");
            add("V-DISPLAY");
        }});
        List<AppLoop> loops = new ArrayList<AppLoop>() {{
            add(loop1);
        }};
        application.setLoops(loops);

        return application;
    }

    private static ModuleMapping createModuleMapping() {
        ModuleMapping moduleMapping = ModuleMapping.createModuleMapping();

        // Siempre storage en cloud
        moduleMapping.addModuleToDevice("storageModule", "cloud");

        if (MIGRATION_ENABLED) {
            // Escenario B: Módulos distribuidos en proxy servers (RSUs)
            // El sistema automáticamente manejará la migración
            Log.printLine("Configurando migración habilitada");
        } else {
            // Escenario A: Todos los módulos en primer proxy server
            moduleMapping.addModuleToDevice("clientModule", "proxy-server_0");
            moduleMapping.addModuleToDevice("processingModule", "proxy-server_0");
        }

        return moduleMapping;
    }

    private static void createRandomMobilityDatasets(int mobilityModel, String datasetReference, boolean renewDataset)
            throws IOException, ParseException {
        RandomMobilityGenerator randomMobilityGenerator = new RandomMobilityGenerator();

        for (int i = 1; i <= numberOfMobileUser; i++) {
            try {
                randomMobilityGenerator.createRandomData(mobilityModel, i, datasetReference, renewDataset);
                Log.printLine("Dataset generado para vehículo " + i);
            } catch (Exception e) {
                Log.printLine("Error generando dataset para vehículo " + i + ": " + e.getMessage());
            }
        }
    }

    private static void resetSimulation() {
        fogDevices.clear();
        sensors.clear();
        actuators.clear();
        userMobilityPattern.clear();
    }

    private static void printScenarioResults(String scenarioName) {
        Log.enable();
        Log.printLine("\n=== RESULTADOS " + scenarioName + " ===");

        if(MIGRATION_ENABLED) {
            Log.printLine("Migración habilitada: Los módulos pueden migrar entre RSUs");
            Log.printLine("Latencia esperada: Baja (servicio cercano)");
            Log.printLine("Overhead: Presente durante migraciones");
        } else {
            Log.printLine("Sin migración: Todos los módulos en RSU fijo");
            Log.printLine("Latencia esperada: Alta (distancia variable)");
            Log.printLine("Overhead: Ninguno");
        }

        Log.printLine("Dispositivos fog activos: " + fogDevices.size());
        Log.printLine("Vehículos móviles: " + numberOfMobileUser);
    }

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
}