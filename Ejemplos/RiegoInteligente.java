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
import org.fog.placement.Controller;
import org.fog.placement.ModuleMapping;
import org.fog.placement.ModulePlacementEdgewards;
import org.fog.placement.ModulePlacementMapping;
import org.fog.policy.AppModuleAllocationPolicy;
import org.fog.scheduler.StreamOperatorScheduler;
import org.fog.utils.FogLinearPowerModel;
import org.fog.utils.FogUtils;
import org.fog.utils.TimeKeeper;
import org.fog.utils.distribution.DeterministicDistribution;

import java.util.*;

public class RiegoInteligente {
    static List<FogDevice> fogDevices = new ArrayList<FogDevice>();
    static List<Sensor> sensors = new ArrayList<Sensor>();
    static List<Actuator> actuators = new ArrayList<Actuator>();
    static int numOfCamps = 4;
    static int numOfSensorsandActuatos = 3;
    private static boolean CLOUD = false;

    public  static void main(String[] args) {
        try {
            Log.printLine("Starting Riego Inteligente...");

            int num_user = 1;
            Calendar calendar = Calendar.getInstance();
            boolean trace_flag = false;

            CloudSim.init(num_user, calendar, trace_flag);

            String appId = "RiegoInteligente";

            FogBroker broker = new FogBroker("broker");
            Log.printLine("Broker creado con ID: " + broker.getId());

            Application application = createApplication(appId, broker.getId());
            application.setUserId(broker.getId());

            createFogDevices(broker.getId(), appId);
            Log.printLine("Fog devices creados: " + fogDevices.size());

            ModuleMapping moduleMapping = ModuleMapping.createModuleMapping();
            for (FogDevice device : fogDevices) {
                if (device.getName().startsWith("d")) {
                    moduleMapping.addModuleToDevice("data_preprocessor", device.getName());
                    moduleMapping.addModuleToDevice("decision_maker", device.getName());
                }
            }

            Controller controller = new Controller("master-controller", fogDevices, sensors, actuators);
            Log.printLine("Controlador creado:"+" "+controller.getName());

            controller.submitApplication(application,
                    (CLOUD) ? (new ModulePlacementMapping(fogDevices, application, moduleMapping))
                            : (new ModulePlacementEdgewards(fogDevices, sensors, actuators, application, moduleMapping)));

            TimeKeeper.getInstance().setSimulationStartTime(Calendar.getInstance().getTimeInMillis());

            CloudSim.startSimulation();
            CloudSim.stopSimulation();

            Log.printLine("Riego Inteligente finalizado correctamente");

        } catch (Exception e) {
            e.printStackTrace(); // Esto es lo que debes tener para ver el error real
        }

    }
    private static void createFogDevices(int userId, String appId) {
        FogDevice cloud = createFogDevice("cloud", 44800, 40000, 100, 10000, 0, 0.01, 16*103, 16*83.25);
        cloud.setParentId(-1);
        fogDevices.add(cloud);
        for(int i=0;i<numOfCamps;i++){
            addCamp(i+"", userId, appId, cloud.getId());
        }
    }
    private static FogDevice addCamp(String id, int userId, String appId, int parentId){
        FogDevice router = createFogDevice("d-"+id, 2800, 4000, 10000, 10000, 1, 0.0, 107.339, 83.4333);
        fogDevices.add(router);
        router.setUplinkLatency(2); // latency of connection between router and proxy server is 2 ms
        for(int i=0;i<numOfSensorsandActuatos;i++){
            String sensorLuzSolarId = id+"-"+i;
            String sensorHumedadId = id+"-"+i;
            String actuatorId = id+"-"+i;
            Sensor sensorLuzSolar = addSensors(sensorLuzSolarId, userId, appId, router.getId(),"LUZ_SOLAR");
            Sensor sensorHumedad = addSensors(sensorHumedadId, userId, appId, router.getId(),"HUMEDAD");
            Actuator actuadorDeRiego = addActuators(actuatorId, userId, appId, router.getId());
        }
        router.setParentId(parentId);
        return router;
    }
    private static Sensor addSensors(String id, int userId, String appId, int parentId, String type){
            Sensor sensor = new Sensor("s-"+id, type, userId, appId, new DeterministicDistribution(5));
            sensors.add(sensor);
            sensor.setGatewayDeviceId(parentId);
            sensor.setLatency(1.0);
            return sensor;
    }
    private static Actuator addActuators(String id, int userId, String appId, int parentId){
        Actuator actuator = new Actuator("a-"+id, userId, appId, "RIEGO");
        actuators.add(actuator);
        actuator.setGatewayDeviceId(parentId);
        actuator.setLatency(1.0);
        return actuator;
    }

    private static FogDevice createFogDevice(String nodeName, long mips,
                                             int ram, long upBw, long downBw, int level, double ratePerMips, double busyPower, double idlePower) {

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
    private static Application createApplication(String appId, int userId){

        Application application = Application.createApplication(appId, userId);
        // Módulos de la aplicación
        application.addAppModule("data_preprocessor", 10);
        application.addAppModule("decision_maker", 10);

// Sensores conectados a preprocesador
        application.addAppEdge("HUMEDAD", "data_preprocessor", 300, 1000, "HUMEDAD", Tuple.UP, AppEdge.SENSOR);
        application.addAppEdge("LUZ_SOLAR", "data_preprocessor", 300, 1000, "LUZ_SOLAR", Tuple.UP, AppEdge.SENSOR);

// Preprocesador envía a módulo de decisión
        application.addAppEdge("data_preprocessor", "decision_maker", 500, 2000, "DATOS_PROCESADOS", Tuple.UP, AppEdge.MODULE);

// Módulo de decisión activa riego
        application.addAppEdge("decision_maker", "RIEGO", 100, 50, 100, "RIEGO", Tuple.DOWN, AppEdge.ACTUATOR);

// Registro en la nube (opcional)
        application.addAppEdge("decision_maker", "cloud_logger", 100, 500, "EVENTO_RIEGO", Tuple.UP, AppEdge.MODULE);

// Mapeo de tuplas
        application.addTupleMapping("data_preprocessor", "HUMEDAD", "DATOS_PROCESADOS", new FractionalSelectivity(1.0));
        application.addTupleMapping("data_preprocessor", "LUZ_SOLAR", "DATOS_PROCESADOS", new FractionalSelectivity(1.0));

        application.addTupleMapping("decision_maker", "DATOS_PROCESADOS", "RIEGO", new FractionalSelectivity(0.2));
        application.addTupleMapping("decision_maker", "DATOS_PROCESADOS", "RIEGO", new FractionalSelectivity(0.2));

// Bucles lógicos (latency-sensitive paths)
        AppLoop loop1 = new AppLoop(Arrays.asList("data_preprocessor", "decision_maker", "RIEGO"));
        application.setLoops(Collections.singletonList(loop1));

        return application;
    }
}
