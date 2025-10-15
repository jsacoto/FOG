package org.fog.test.perfeval;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.LinkedList;
import java.util.List;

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
import org.fog.entities.Actuator;
import org.fog.entities.FogBroker;
import org.fog.entities.FogDevice;
import org.fog.entities.FogDeviceCharacteristics;
import org.fog.entities.Sensor;
import org.fog.entities.Tuple;
import org.fog.placement.Controller;
import org.fog.placement.ModuleMapping;
import org.fog.placement.ModulePlacementMapping;
import org.fog.policy.AppModuleAllocationPolicy;
import org.fog.scheduler.StreamOperatorScheduler;
import org.fog.utils.FogLinearPowerModel;
import org.fog.utils.FogUtils;
import org.fog.utils.TimeKeeper;
import org.fog.utils.distribution.DeterministicDistribution;

/*
 * EHealthCentralized
 * Escenario e-Health centralizado con iFogSim.
 * Procesamiento en la nube; gateways y sensores envían datos hacia el cloud.
 * Estructura:
 *  - main: configura CloudSim, broker, aplicación y topología.
 *  - createFogDevices: construye cloud → hospitalServer → homeGateway → sensores.
 *  - createFogDevice: helper para crear dispositivos con recursos y energía.
 *  - createApplication: define módulos y flujos de datos.
 * Objetivo: comparar latencia y consumo frente al escenario distribuido.
 */
public class EHealthCentralized {
    static List<FogDevice> fogDevices = new ArrayList<FogDevice>();
    static List<Sensor> sensors = new ArrayList<Sensor>();
    static List<Actuator> actuators = new ArrayList<Actuator>();

    static int numSensors = 3;
    static boolean CLOUD = true;

    public static void main(String[] args) {
        Log.printLine("Starting EHealth Centralized...");

        try {
            // Configurar CloudSim y desactivar log detallado
            Log.disable();
            int num_user = 1;
            Calendar calendar = Calendar.getInstance();
            boolean trace_flag = false;

            // Inicializar CloudSim con usuario, calendario y trazas
            CloudSim.init(num_user, calendar, trace_flag);

            String appId = "eHealth";

            // Crear broker (gestor de la aplicación)
            FogBroker broker = new FogBroker("broker");

            // Crear aplicación y asignar usuario
            Application application = createApplication(appId, broker.getId());
            application.setUserId(broker.getId());

            // Construir jerarquía Fog/Cloud y sensores
            createFogDevices(broker.getId(), appId);

            Controller controller = null;

            // Asignación de módulos: centralizado en cloud
            ModuleMapping moduleMapping = ModuleMapping.createModuleMapping();

            // Colocar todos los módulos en la nube para centralización
            moduleMapping.addModuleToDevice("client", "cloud");
            moduleMapping.addModuleToDevice("ms-ingestion", "cloud");
            moduleMapping.addModuleToDevice("ms-anomaly-detection", "cloud");
            moduleMapping.addModuleToDevice("ms-patient-record", "cloud");

            // Crear controlador y enviar la aplicación con política centralizada
            controller = new Controller("master-controller", fogDevices, sensors, actuators);

            // Usar ModulePlacementMapping para colocar todo en cloud
            controller.submitApplication(application,
                    new ModulePlacementMapping(fogDevices, application, moduleMapping));

            TimeKeeper.getInstance().setSimulationStartTime(Calendar.getInstance().getTimeInMillis());

            // Iniciar simulación
            CloudSim.startSimulation();

            // Detener simulación
            CloudSim.stopSimulation();

            Log.printLine("EHealth Centralized finished!");
        } catch (Exception e) {
            e.printStackTrace();
            Log.printLine("Unwanted errors happen");
        }
    }

    /**
     * Crea la jerarquía de dispositivos: cloud → hospitalServer → homeGateway,
     * y registra sensores conectados al gateway del hogar.
     * @param userId id del usuario/broker
     * @param appId id de la aplicación
     */
    private static void createFogDevices(int userId, String appId) {
        FogDevice cloud = createFogDevice("cloud", 44800, 40000, 100, 10000, 0, 0.01, 16*103, 16*83.25);
        cloud.setParentId(-1);
        fogDevices.add(cloud);

        FogDevice hospitalServer = createFogDevice("hospitalServer", 2800, 4000, 10000, 10000, 1, 0.0, 107.339, 83.4333);
        hospitalServer.setParentId(cloud.getId());
        hospitalServer.setUplinkLatency(100);
        fogDevices.add(hospitalServer);

        FogDevice homeGateway = createFogDevice("homeGateway", 1000, 1000, 10000, 270, 2, 0, 87.53, 82.44);
        homeGateway.setParentId(hospitalServer.getId());
        homeGateway.setUplinkLatency(2);
        fogDevices.add(homeGateway);

        // Crear sensores
        for(int i = 0; i < numSensors; i++) {
            Sensor sensor = new Sensor("s-"+i, "eHealth", userId, appId, new DeterministicDistribution(10));
            sensors.add(sensor);
            sensor.setGatewayDeviceId(homeGateway.getId());
            sensor.setLatency(1.0);
        }
    }

    /**
     * Helper para crear un FogDevice con recursos, ancho de banda y modelo de energía.
     */
    private static FogDevice createFogDevice(String nodeName, long mips,
                                             int ram, long upBw, long downBw, int level, double ratePerMips, double busyPower, double idlePower) {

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

        fogdevice.setLevel(level);
        return fogdevice;
    }

    /**
     * Define la aplicación e-Health con sus módulos y flujos de datos.
     * El escenario centralizado mapea todos los módulos a cloud vía ModuleMapping.
     */
    @SuppressWarnings({"serial"})
    private static Application createApplication(String appId, int userId) {

        Application application = Application.createApplication(appId, userId);

        // Definir módulos de la aplicación
        application.addAppModule("client", 10);
        application.addAppModule("ms-ingestion", 10);
        application.addAppModule("ms-anomaly-detection", 1000);
        application.addAppModule("ms-patient-record", 10);

        // Definir conexiones entre módulos (consistentes con el distribuido)
        application.addAppEdge("eHealth", "client", 1000, 1000, "Sensor", Tuple.UP, AppEdge.SENSOR);
        application.addAppEdge("client", "ms-ingestion", 1000, 1000, "Client", Tuple.UP, AppEdge.MODULE);
        application.addAppEdge("ms-ingestion", "ms-anomaly-detection", 1000, 1000, "Ingestion", Tuple.UP, AppEdge.MODULE);
        application.addAppEdge("ms-anomaly-detection", "ms-patient-record", 1000, 1000, "AnomalyDetection", Tuple.UP, AppEdge.MODULE);

        // Mapeo de tuplas (igual que en el distribuido)
        application.addTupleMapping("client", "eHealth", "Client", new FractionalSelectivity(1.0));
        application.addTupleMapping("ms-ingestion", "Client", "Ingestion", new FractionalSelectivity(1.0));
        application.addTupleMapping("ms-anomaly-detection", "Ingestion", "AnomalyDetection", new FractionalSelectivity(1.0));
        application.addTupleMapping("ms-patient-record", "AnomalyDetection", "PatientRecord", new FractionalSelectivity(0.1));

        // Definir loop para monitoreo de latencia
        final AppLoop loop1 = new AppLoop(new ArrayList<String>() {{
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

        return application;
    }
}