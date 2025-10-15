package org.fog.test.perfeval;

import org.cloudbus.cloudsim.Host;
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

public class SmartHome {
    static List<FogDevice> fogDevices = new ArrayList<>();
    static List<Sensor> sensors = new ArrayList<>();
    static List<Actuator> actuators = new ArrayList<>();
    private static boolean CLOUD = false;

    public static void main(String[] args) {
                CLOUD = true;
                initialazingSimulation1(1,"SmartHomeAppWithFog");
                CLOUD = false;
                initialazingSimulation1(2,"SmartHomeAppWithoutFog");
    }
    private static void initialazingSimulation1(int id, String appId ){
            try {
                System.out.println("Starting Smart Home Simulation n-"+id+" ...");
                int num_user = 1;
                Calendar calendar = Calendar.getInstance();
                boolean trace_flag = false;

                CloudSim.init(num_user, calendar, trace_flag);


                // Create broker and application
                FogBroker broker = new FogBroker("broker");

                Application application = createApplication(appId, broker.getId());
                application.setUserId(broker.getId());

                // Create fogDevices
                createFogDevices(broker.getId(), appId);

                ModuleMapping moduleMapping = ModuleMapping.createModuleMapping();
                    if (CLOUD) {
                        moduleMapping.addModuleToDevice("DetectarPersona", "cloud");
                    } else {
                        moduleMapping.addModuleToDevice("DetectarPersona", "gateway");
                    }



                Controller controller = new Controller("master-controller", fogDevices, sensors,actuators);

                controller.submitApplication(application,0,
                        new ModulePlacementEdgewards(fogDevices, sensors, actuators, application, moduleMapping));
                TimeKeeper.getInstance().setSimulationStartTime(Calendar.getInstance().getTimeInMillis());


                CloudSim.startSimulation();
                CloudSim.stopSimulation();

            } catch (Exception e) {
                throw new RuntimeException(e);
            }
    }
    private static void createFogDevices(int userId, String appId){
        FogDevice cloud = createFogDevice("cloud", 44800, 40000, 100, 10000, 0, 0.1, 16*103, 16*83.25);
        cloud.setParentId(-1);
        fogDevices.add(cloud);
        createFogDevice(userId,appId,cloud.getId());
    }
    private static void createFogDevice(int userId,String appId,int parentId){
        FogDevice fogNode = createFogDevice("gateway", 2800, 4000, 10000, 10000,1, 0.0, 107.339,83.4333);
        fogDevices.add(fogNode);
        fogNode.setUplinkLatency(100);
        fogNode.setParentId(parentId);
        addSensors("S1",userId,appId,fogNode.getId(),"DETECTOR_DE_PRESENCIA");
        addActuators("A1",userId,appId,fogNode.getId());
    }
    private static Sensor addSensors(String id, int userId, String appId, int parentId, String type){
        Sensor sensor = new Sensor(id, type, userId, appId, new DeterministicDistribution(5));
        sensors.add(sensor);
        sensor.setGatewayDeviceId(parentId);
        sensor.setLatency(5.0);
        return sensor;
    }
    private static Actuator addActuators(String id, int userId, String appId, int parentId){
        Actuator actuator = new Actuator(id, userId, appId, "LUZ-INTELIGENTE");
        actuators.add(actuator);
        actuator.setGatewayDeviceId(parentId);
        actuator.setLatency(5.0);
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
    private static Application createApplication(String appId, int userId) {
        Application application = Application.createApplication(appId,userId);

        // Define application modules and their characteristics
        application.addAppModule("DetectarPersona", 10); // Example module with 10 MIPS


        // Define communication between modules
        application.addAppEdge("DETECTOR_DE_PRESENCIA", "DetectarPersona", 1000, 1000, "SensorData", Tuple.UP, AppEdge.SENSOR);
        application.addAppEdge("DetectarPersona", "LUZ-INTELIGENTE", 1000, 1000, "LUZ-INTELIGENTE", Tuple.DOWN, AppEdge.ACTUATOR);
        //mapeo de tuplas
        application.addTupleMapping("DetectarPersona","DETECTOR_DE_PRESENCIA","LUZ-INTELIGENTE", new FractionalSelectivity(0.2));
        //bucles
        AppLoop loop1 = new AppLoop(Arrays.asList("DetectarPersona","LUZ-INTELIGENTE"));
        application.setLoops(Collections.singletonList(loop1));
        return application;
    }
}