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
import org.fog.entities.*;
import org.fog.entities.PlacementRequest;
import org.fog.placement.Controller;
import org.fog.placement.MicroservicesController;
import org.fog.placement.ModuleMapping;
import org.fog.placement.PlacementLogicFactory;
import org.fog.placement.ModulePlacementMapping;
import org.fog.policy.AppModuleAllocationPolicy;
import org.fog.scheduler.StreamOperatorScheduler;
import org.fog.utils.FogLinearPowerModel;
import org.fog.utils.FogUtils;
import org.fog.utils.TimeKeeper;
import org.fog.utils.distribution.DeterministicDistribution;

import java.util.*;


/*
 * EHealthDistributed
 * Escenario e-Health distribuido usando iFogSim.
 * Los microservicios se reparten entre homeGateway, hospitalServer y cloud
 * para reducir latencia y balancear carga.
 * Estructura:
 *  - main: configura CloudSim, crea la topología y orquesta la colocación.
 *  - createFogDevices/createSensors: construye jerarquía y sensores.
 *  - createFogDevice: helper para instanciar MicroserviceFogDevice.
 *  - createApplication: define módulos y flujos de datos.
 */
public class EHealthDistributed {
    // fogDevices
    static List<FogDevice> fogDevices = new ArrayList<FogDevice>();
    static List<Sensor> sensors = new ArrayList<Sensor>();
    static List<Actuator> actuators = new ArrayList<Actuator>();
    static List<Application> applications = new ArrayList<Application>();
    static boolean CLOUD = true; // true if cloud is used, false if not
    //cluster link latency 2ms
    static Double clusterLatency = 2.0;
    // number sensors
    static int numSensors = 3;

    public static void main(String[] args) {
        try {
            // Inicializar CloudSim y desactivar logs detallados
            Log.disable();
            int num_users = 1;
            Calendar calendar = Calendar.getInstance();
            boolean trace_flag = false;

            CloudSim.init(num_users, calendar, trace_flag);
            String appId = "eHealth";
            // Crear broker y aplicación
            FogBroker broker = new FogBroker("broker");
            Application application = createApplication(appId, broker.getId());
            application.setUserId(broker.getId());

            // Registrar aplicación y construir la topología Fog
            applications.add(application);
            createFogDevices(broker.getId());
            // Configuración de clusters/latencia para control distribuido
            List<Integer> clusterLevelIdentifiers = new ArrayList<>();
            clusterLevelIdentifiers.add(2);
            Map<Integer, List<FogDevice>> monitored = new HashMap<>();
            for (FogDevice f : fogDevices) {
                if (((MicroserviceFogDevice) f).getDeviceType() == MicroserviceFogDevice.FON || ((MicroserviceFogDevice) f).getDeviceType() == MicroserviceFogDevice.CLOUD) {
                    List<FogDevice> fogDevices = new ArrayList<>();
                    fogDevices.add(f);
                    monitored.put(f.getId(), fogDevices);
                    ((MicroserviceFogDevice) f).setFonID(f.getId());
                }
                if (((MicroserviceFogDevice) f).getDeviceType() == MicroserviceFogDevice.CLIENT) {
                    ((MicroserviceFogDevice) f).setFonID(f.getParentId());
                }
            }
                // Escenario Distribuido: Usar MicroservicesController
                System.out.println("=== ESCENARIO DISTRIBUIDO ===");
                System.out.println("Microservicios distribuidos según la jerarquía");

                int placementMicroservices = PlacementLogicFactory.DISTRIBUTED_MICROSERVICES_PLACEMENT;
                // Controlador de microservicios con lógica de colocación distribuida
                MicroservicesController microservicesController = new MicroservicesController("controller", fogDevices, sensors, applications, clusterLevelIdentifiers, clusterLatency, placementMicroservices, monitored);
                List<PlacementRequest> placementRequests = new ArrayList<>();
                for (Sensor s : sensors) {
                    Map<String, Integer> placedMicroservicesMap = new HashMap<>();
                    // "client" y "ms-ingestion" en el gateway del hogar
                    placedMicroservicesMap.put("client", s.getGatewayDeviceId());
                    placedMicroservicesMap.put("ms-ingestion", s.getGatewayDeviceId());

                    // Buscar hospitalServer y cloud en la lista de dispositivos
                    int hospitalId = -1, cloudId = -1;
                    for (FogDevice d : fogDevices) {
                        if (d.getName().equals("hospitalServer")) hospitalId = d.getId();
                        if (d.getName().equals("cloud")) cloudId = d.getId();
                    }

                    // "ms-anomaly-detection" en hospital
                    if (hospitalId != -1) {
                        placedMicroservicesMap.put("ms-anomaly-detection", hospitalId);
                    }

                    // "ms-patient-record" en cloud
                    if (cloudId != -1) {
                        placedMicroservicesMap.put("ms-patient-record", cloudId);
                    }
                    PlacementRequest p = new PlacementRequest(
                            s.getAppId(), s.getId(), s.getGatewayDeviceId(), placedMicroservicesMap
                    );
                    placementRequests.add(p);
                }
                microservicesController.submitPlacementRequests(placementRequests, 0);

            TimeKeeper.getInstance().setSimulationStartTime(Calendar.getInstance().getTimeInMillis());
            CloudSim.startSimulation();
            CloudSim.stopSimulation();
            Log.printLine("EHealth simulation finished!");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    /**
     * Construye la jerarquía Fog (cloud → hospitalServer → homeGateway)
     * y conecta sensores al gateway del hogar.
     */
    private static void createFogDevices ( int userId){
        FogDevice cloud = createFogDevice("cloud", 100000, 100000, 100000, 100000, 0,0.01, 16 * 103, 16 * 83.25, MicroserviceFogDevice.CLOUD);
        cloud.setParentId(-1);
        fogDevices.add(cloud);
        FogDevice hospitalServer = createFogDevice("hospitalServer", 10000, 10000, 10000, 10000, 0,0.01, 16 * 103, 16 * 83.25, MicroserviceFogDevice.FON);
        hospitalServer.setParentId(cloud.getId());
        fogDevices.add(hospitalServer);
        FogDevice homeGateway = createFogDevice("homeGateway", 1000, 1000, 1000, 1000, 0,0.01, 16 * 103, 16 * 83.25, MicroserviceFogDevice.CLIENT);
        homeGateway.setParentId(hospitalServer.getId());
        fogDevices.add(homeGateway);
        createSensors("s-",userId, homeGateway.getId());
    }
    /**
     * Crea y registra sensores para la aplicación e-Health.
     */
    private static void createSensors(String id, int userId, int parentId) {
        Application application = applications.get(0);
        String appId = application.getAppId();
        for (int i = 0; i < numSensors; i++) {
            Sensor sensor = new Sensor(id + i, "eHealth", userId, appId, new DeterministicDistribution(10));
            sensor.setApp(application);
            sensor.setGatewayDeviceId(parentId);
            sensor.setLatency(1.0);
            sensors.add(sensor);
        }
    }
    /**
     * Helper para instanciar MicroserviceFogDevice con recursos y modelo energético.
     */
    private static MicroserviceFogDevice createFogDevice(String nodeName, long mips,
                                                         int ram, long upBw, long downBw, int level, double ratePerMips, double busyPower, double idlePower, String deviceType) {

        List<Pe> peList = new ArrayList<Pe>();

        // 3. Create PEs and add these into a list.
        peList.add(new Pe(0, new PeProvisionerOverbooking(mips))); // need to store Pe id and MIPS Rating

        int hostId = FogUtils.generateEntityId();
        long storage = 1000000; // host storage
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

        String arch = "x86"; // system architecture
        String os = "Linux"; // operating system
        String vmm = "Xen";
        double time_zone = 10.0; // time zone this resource located
        double cost = 3.0; // the cost of using processing in this resource
        double costPerMem = 0.05; // the cost of using memory in this resource
        double costPerStorage = 0.001; // the cost of using storage in this
        // resource
        double costPerBw = 0.0; // the cost of using bw in this resource
        LinkedList<Storage> storageList = new LinkedList<Storage>(); // we are not adding SAN
        // devices by now

        FogDeviceCharacteristics characteristics = new FogDeviceCharacteristics(
                arch, os, vmm, host, time_zone, cost, costPerMem,
                costPerStorage, costPerBw);

        MicroserviceFogDevice fogdevice = null;
        try {
            fogdevice = new MicroserviceFogDevice(nodeName, characteristics,
                    new AppModuleAllocationPolicy(hostList), storageList, 10, upBw, downBw, 1250000, 0, ratePerMips, deviceType);
        } catch (Exception e) {
            e.printStackTrace();
        }

        fogdevice.setLevel(level);
        return fogdevice;
    }
    /**
     * Define la aplicación e-Health y sus flujos de datos para el escenario distribuido.
     */
    private static Application createApplication(String appId, int userId) {
        Application application = Application.createApplication(appId, userId);

        // Definir módulos de la aplicación
        application.addAppModule("client", 10);
        application.addAppModule("ms-ingestion", 10);
        application.addAppModule("ms-anomaly-detection", 1000);
        application.addAppModule("ms-patient-record", 10);
        // Distribuido
            // Definir conexiones entre módulos
            application.addAppEdge("eHealth", "client", 1000, 1000, "Sensor", Tuple.UP, AppEdge.SENSOR);
            application.addAppEdge("client", "ms-ingestion", 1000, 1000, "Client", Tuple.UP, AppEdge.MODULE);
            application.addAppEdge("ms-ingestion", "ms-anomaly-detection", 1000, 1000, "Ingestion", Tuple.UP, AppEdge.MODULE);
            application.addAppEdge("ms-anomaly-detection", "ms-patient-record", 1000, 1000, "AnomalyDetection", Tuple.UP, AppEdge.MODULE);
            // Mapeo de tuplas corregido - usando nombres consistentes
            application.addTupleMapping("client", "eHealth", "Client", new FractionalSelectivity(1.0));
            application.addTupleMapping("ms-ingestion", "Client", "Ingestion", new FractionalSelectivity(1.0));
            application.addTupleMapping("ms-anomaly-detection", "Ingestion", "AnomalyDetection", new FractionalSelectivity(1.0));
            application.addTupleMapping("ms-patient-record", "AnomalyDetection", "PatientRecord", new FractionalSelectivity(0.1));
            final AppLoop loop1 = new AppLoop(new ArrayList<String>(){{
                add("eHealth");
                add("client");
                add("ms-ingestion");
                add("ms-anomaly-detection");
                add("ms-patient-record");
            }});
            List<AppLoop> loops = new ArrayList<AppLoop>() {{
                add(loop1);
            }};
            application.setLoops(loops);
            application.createDAG();
            return application;
    }
}
