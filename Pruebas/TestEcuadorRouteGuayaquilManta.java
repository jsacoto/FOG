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

public class TestEcuadorRouteGuayaquilManta {
    //parameters
    private static final int NUM_VEHICLES = 100;
    private static final int TRANSMISSION_INTERVAL_SEC = 5;
    static List<FogDevice> fogDevices = new ArrayList<FogDevice>();
    static List<Sensor> sensors = new ArrayList<Sensor>();
    static List<Actuator> actuators = new ArrayList<Actuator>();
    private static boolean CLOUD = true; // true for cloud, false for edge placement

    public static void main(String[] args) {
        try {
            Log.printLine("Starting Ecuador Route Guayaquil to Manta Test...");

            // Initialize CloudSim
            int numUser = 1;
            Calendar calendar = Calendar.getInstance();
            boolean traceFlag = false;
            CloudSim.init(numUser, calendar, traceFlag);

            String appId = "EcuadorRouteGuayaquilManta"; // identifier of the application

            FogBroker broker = new FogBroker("broker");
            Log.printLine("Broker creado con ID: " + broker.getId());

            // step 3. Define the application
            Application application = createApplication(appId, broker.getId());
            application.setUserId(broker.getId());

            /* Step 1. Create Fog devices (cloud + 3 edge nodes) */
            FogDevice cloud = createFogDevice("cloud", 44800, 40000, 100, 10000, 0, 0.01,16*103,16*83.25);
            cloud.setParentId(-1);
            fogDevices.add(cloud);
            FogDevice guayaquilNode = createFogDevice("edge-Guayaquil", 8000, 8000, 100, 10000, 1, 0.0, 107.339,83.4333);
            fogDevices.add(guayaquilNode);
            guayaquilNode.setParentId(cloud.getId());
            guayaquilNode.setUplinkLatency(80); // Latency (ms) to cloud

            FogDevice puertoCayoNode = createFogDevice("edge-PuertoCayo", 6000, 4000, 100, 10000, 2, 0.0,107.339,83.4333);
            fogDevices.add(puertoCayoNode);
            puertoCayoNode.setParentId(guayaquilNode.getId());
            puertoCayoNode.setUplinkLatency(40); // Latency (ms) to Guayaquil

            FogDevice mantaNode = createFogDevice("edge-Manta", 8000, 8000, 100, 10000, 3, 0.0,107.339,83.4333);
            fogDevices.add(mantaNode);
            mantaNode.setParentId(puertoCayoNode.getId());
            mantaNode.setUplinkLatency(30); // Latency (ms) to Puerto Cayo

            System.out.println("Fog devices creados: " + fogDevices.size());

            System.out.println("cloud ID: " + cloud.getId());
            System.out.println("guayaquilNode ID: " + guayaquilNode.getId() + ", parent: " + guayaquilNode.getParentId());
            System.out.println("puertoCayoNode ID: " + puertoCayoNode.getId() + ", parent: " + puertoCayoNode.getParentId());
            System.out.println("mantaNode ID: " + mantaNode.getId() + ", parent: " + mantaNode.getParentId());

            //sensor and actuator creation
            for (int i = 0; i < NUM_VEHICLES; i++) {
                String sensorId = "vehicleSensor-" + i;
                String actuatorId = "display-" + i;
                Sensor s = new Sensor(sensorId, "VEHICLE_GPS", broker.getId(), appId, new DeterministicDistribution(TRANSMISSION_INTERVAL_SEC));
                Actuator a = new Actuator(actuatorId,broker.getId(),appId, "DISPLAY");
                FogDevice assigned = selectEdgeForVehicle(i, guayaquilNode, puertoCayoNode, mantaNode);
                if (assigned == null) throw new RuntimeException("FogDevice is null for vehicle " + i);
                s.setGatewayDeviceId(assigned.getId());
                s.setLatency(1.0);
                sensors.add(s);
                a.setGatewayDeviceId(assigned.getId());
                a.setLatency(1.0);
                actuators.add(a);
            }

            // Step 4. Mapping modules to devices
            ModuleMapping moduleMapping = ModuleMapping.createModuleMapping();
            if(CLOUD) moduleMapping.addModuleToDevice("Analytics", cloud.getName()); // Cloud

            for(FogDevice device : fogDevices) {
                if (device.getName().startsWith("edge-")) {
                    moduleMapping.addModuleToDevice("PreProcess", device.getName()); // Edge devices
                }
            }

            // Step 5. Controller and placement
            Controller controller = new Controller("master-controller", fogDevices, sensors, actuators);

            Log.printLine("Controlador creado:"+" "+controller.getName());

            controller.submitApplication(application,
                    (CLOUD) ? (new ModulePlacementMapping(fogDevices, application, moduleMapping))
                            : (new ModulePlacementEdgewards(fogDevices, sensors, actuators, application, moduleMapping)));

            TimeKeeper.getInstance().setSimulationStartTime(Calendar.getInstance().getTimeInMillis());
            // Start the simulation
            CloudSim.startSimulation();
            // MÉTRICAS AL FINALIZAR LA SIMULACIÓN
            System.out.println("========== Simulation finished! ==========");

            // 1. Uso de recursos y consumo energético
            for (FogDevice device : fogDevices) {
                System.out.println("[" + device.getName() + "] CPU Utilización: " + device.getHost().getUtilizationOfCpu());
                System.out.println("[" + device.getName() + "] RAM usada: " + device.getHost().getRamProvisioner().getUsedRam());
                System.out.println("[" + device.getName() + "] Energía consumida: " + device.getEnergyConsumption());
            }

            // 2. Latencia y tiempo de respuesta
            TimeKeeper tk = TimeKeeper.getInstance();
            System.out.println("Latencia promedio: " + tk.getAverageLatency());

            // 3. Número de tuplas procesadas
            // Nota: Si TimeKeeper no tiene getTupleCount, esto es solo ilustrativo
            try {
                System.out.println("Tuplas procesadas por PreProcess: " + tk.getTupleCount("PreProcess"));
                System.out.println("Tuplas procesadas por Analytics: " + tk.getTupleCount("Analytics"));
            } catch (Exception e) {
                System.out.println("No se pudo obtener el número de tuplas procesadas por módulo (verifique implementación de TimeKeeper).");
            }

            // 4. Cuellos de botella
            for (FogDevice device : fogDevices) {
                double cpuUtil = device.getHost().getUtilizationOfCpu();
                if (cpuUtil > 0.9) {
                    System.out.println("[ALERTA] Posible cuello de botella en CPU de " + device.getName());
                }
            }

        } catch (Exception e) {
            throw new RuntimeException(e);
        }

    }
    private static FogDevice selectEdgeForVehicle(int vehicleIndex, FogDevice guayaquil, FogDevice pCayo, FogDevice manta) {
        if (vehicleIndex < NUM_VEHICLES / 3)
            return guayaquil;
        else if (vehicleIndex < 2 * NUM_VEHICLES / 3)
            return pCayo;
        else
            return manta;
    }
    private static Application createApplication(String appId, int userId) {
        Application app = Application.createApplication(appId, userId);
        //modulos
        app.addAppModule("PreProcess", 2000, 1000, 1000); // Module for pre-processing
        app.addAppModule("Analytics", 4000, 2000, 2000); // Module for analytics
        //edges
        app.addAppEdge("VEHICLE_GPS", "PreProcess", TRANSMISSION_INTERVAL_SEC, 500, "VEHICLE_GPS", Tuple.UP, AppEdge.SENSOR);
        app.addAppEdge("PreProcess", "Analytics", 100, 1000, "ANALYTICS_TUPLE", Tuple.UP, AppEdge.MODULE);
        app.addAppEdge("Analytics", "DISPLAY", 100, 50, "DISPLAY", Tuple.DOWN, AppEdge.ACTUATOR);
        //edges for sensors and actuators
        app.addTupleMapping("PreProcess", "VEHICLE_GPS", "ANALYTICS_TUPLE", new FractionalSelectivity(1.0));
        app.addTupleMapping("Analytics", "ANALYTICS_TUPLE", "DISPLAY", new FractionalSelectivity(1.0));
        //LOOPS
        AppLoop loop1 = new AppLoop(new ArrayList<String>(){{add("PreProcess"); add("Analytics");}});
        AppLoop loop2 = new AppLoop(new ArrayList<String>(){{add("Analytics"); add("DISPLAY");}});
        List<AppLoop> loops = new ArrayList<AppLoop>(){{add(loop1);add(loop2);}};
        app.setLoops(loops);
        return app;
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

}
