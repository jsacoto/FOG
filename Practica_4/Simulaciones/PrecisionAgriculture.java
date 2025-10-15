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
import org.fog.application.AppModule;
import org.fog.application.Application;
import org.fog.application.selectivity.FractionalSelectivity;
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

public class PrecisionAgriculture {
    static List<FogDevice> fogDevices = new ArrayList<>();
    static List<Sensor> sensors = new ArrayList<>();
    static List<Actuator> actuators = new ArrayList<>();
    static int numOfCamps = 16;
    static int numOfSensorsPerCamp = 10;
    static boolean ENERGY_SAVING_MODE = false; // true for Energy Saving Mode, false for Performance Mode

    public static void main(String[] args) {
        Log.printLine("Starting Precision Agriculture Simulation...");
        try {
            Log.disable();
            int numUser = 1;   // number of cloud users
            Calendar calendar = Calendar.getInstance();
            boolean traceFlag = false;  // mean trace events
            CloudSim.init(numUser, calendar, traceFlag);
            String appId = "PrecisionAgriculture";
            FogBroker broker = new FogBroker("broker");

            Application application = createApplication(appId, broker.getId());
            application.setUserId(broker.getId());

            createFogDevices(broker.getId(), appId);

            ModulePlacement placementPolicy;
            if(ENERGY_SAVING_MODE){
                System.out.println(" === Escenario B (Energy Saving Mode) === ");
                placementPolicy = new EnergySavingPolicy(fogDevices, sensors, actuators, application);
            }else {
                System.out.println(" === Escenario A (Performance Mode) === ");
                placementPolicy = new PerformancePolicy(fogDevices, sensors, actuators, application);
            }

            Controller controller = new Controller("master-controller", fogDevices, sensors, actuators);
            controller.submitApplication(application, placementPolicy);

            TimeKeeper.getInstance().setSimulationStartTime(Calendar.getInstance().getTimeInMillis());

            CloudSim.startSimulation();
            CloudSim.stopSimulation();
        }catch (Exception e) {
            e.printStackTrace();
        }
    }
    private static void createFogDevices(int userId, String appId) {
        FogDevice cloud = createFogDevice("cloud", 44800, 40000, 10000, 10000, 0, 0.01, 16*103, 107);
        cloud.setParentId(-1);
        fogDevices.add(cloud);
        for(int i = 0; i < numOfCamps; i++) {
            FogDevice gateway = createFogDevice("gateway-"+i, 2800, 4000, 5000, 5000, 2, 0.1, 100, 80);
            gateway.setParentId(cloud.getId());
            gateway.setUplinkLatency(100);
            fogDevices.add(gateway);
            for (int j = 0; j < numOfSensorsPerCamp; j++) {
                Sensor sensor = new Sensor("sensor-"+i+"-"+j, "SOIL_MOISTURE", userId, appId, new DeterministicDistribution(5));
                sensor.setGatewayDeviceId(gateway.getId());
                sensor.setLatency(6.0);
                sensors.add(sensor);
                Actuator actuator = new Actuator("actuator-"+i+"-"+j, userId, appId, "IRRIGATION_VALVE");
                actuator.setGatewayDeviceId(gateway.getId());
                actuator.setLatency(1.0);
                actuators.add(actuator);
            }
        }


    }
    private static Application createApplication(String appId, int userId) {
        Application application = Application.createApplication(appId, userId);

        application.addAppModule("sensorDataProcessor", 10);
        application.addAppModule("irrigationController", 10);
        application.addAppModule("dataAggregator", 10);
        application.addAppModule("alertSystem", 10);

        application.addAppEdge("SOIL_MOISTURE", "sensorDataProcessor", 1000, 500, "SOIL_DATA", Tuple.UP, AppEdge.SENSOR);
        application.addAppEdge("sensorDataProcessor", "irrigationController", 1000, 500, "PROCESSED_DATA", Tuple.UP, AppEdge.MODULE);
        application.addAppEdge("irrigationController", "IRRIGATION_VALVE", 100, 500, 200, "IRRIGATION_COMMAND", Tuple.DOWN, AppEdge.ACTUATOR);

        application.addTupleMapping("sensorDataProcessor", "SOIL_MOISTURE", "PROCESSED_DATA", new FractionalSelectivity(1.0));
        application.addTupleMapping("irrigationController", "PROCESSED_DATA", "IRRIGATION_COMMAND", new FractionalSelectivity(1.0));

        final AppLoop loop1 = new AppLoop(new ArrayList<String>(){{
            add("SOIL_MOISTURE");
            add("sensorDataProcessor");
        }});
        final AppLoop loop2 = new AppLoop(new ArrayList<String>(){{
            add("irrigationController");
            add("IRRIGATION_VALVE");
        }});
        List<AppLoop> loops = new ArrayList<AppLoop>(){{
            add(loop1);
            add(loop2);
        }};
        application.setLoops(loops);

        return application;
    }

    private static FogDevice createFogDevice(String nodeName, long mips, int ram, long upBw, long downBw, int level, double ratePerMips, double busyPower, double idlePower) {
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

    static class PerformancePolicy extends ModulePlacement{
            private List<Sensor> sensors;
            private List<Actuator> actuators;

            public PerformancePolicy(List<FogDevice> fogDevices, List<Sensor> sensors,
                                     List<Actuator> actuators, Application application) {
                this.setFogDevices(fogDevices);
                this.setApplication(application);
                this.setSensors(sensors);
                this.setActuators(actuators);
                this.setModuleToDeviceMap(new HashMap<>());
                this.setDeviceToModuleMap(new HashMap<>());
                this.setModuleInstanceCountMap(new HashMap<>());

                for(FogDevice device : getFogDevices()) {
                    getModuleInstanceCountMap().put(device.getId(), new HashMap<>());
                }

                mapModules();
            }

        public List<Actuator> getActuators() {
            return actuators;
        }

        public void setActuators(List<Actuator> actuators) {
            this.actuators = actuators;
        }

        public List<Sensor> getSensors() {
            return sensors;
        }

        public void setSensors(List<Sensor> sensors) {
            this.sensors = sensors;
        }

        @Override
            protected void mapModules() {
                // Estrategia: Distribuir módulos para minimizar latencia
                List<FogDevice> availableDevices = new ArrayList<>(getFogDevices());
                List<AppModule> modules = getApplication().getModules();

                // Remover cloud de distribución local para módulos críticos
                availableDevices.removeIf(device -> device.getName().equals("cloud"));

                // Distribuir módulos de procesamiento entre dispositivos edge
                int deviceIndex = 0;
                for(AppModule module : modules) {
                    if(!module.getName().equals("clientModule")) {
                        FogDevice targetDevice = availableDevices.get(deviceIndex % availableDevices.size());
                        createModuleInstanceOnDevice(module, targetDevice);
                        deviceIndex++;

                        System.out.println("Performance Policy: Placing " + module.getName() +
                                " on " + targetDevice.getName() + " for load distribution");
                    }
                }

                // Colocar clientModule en gateways
                for(FogDevice device : availableDevices) {
                    if(device.getName().startsWith("gateway")) {
                        System.out.println("Placing clientModule on " + getApplication().getModuleNames());
                        AppModule clientModule = getApplication().getModuleByName("clientModule");
                        if(clientModule != null) {
                            createModuleInstanceOnDevice(clientModule, device);
                        }
                    }
                }
            }
    }
    static class EnergySavingPolicy extends ModulePlacement{


        private List<Sensor> sensors;
        private List<Actuator> actuators;
        private static final double ENERGY_THRESHOLD = 0.7; // 70% de utilización antes de usar nuevo nodo

        public EnergySavingPolicy(List<FogDevice> fogDevices, List<Sensor> sensors,
                                  List<Actuator> actuators, Application application) {
            this.setFogDevices(fogDevices);
            this.setApplication(application);
            this.setSensors(sensors);
            this.setActuators(actuators);
            this.setModuleToDeviceMap(new HashMap<>());
            this.setDeviceToModuleMap(new HashMap<>());
            this.setModuleInstanceCountMap(new HashMap<>());

            for(FogDevice device : getFogDevices()) {
                getModuleInstanceCountMap().put(device.getId(), new HashMap<>());
            }

            mapModules();
        }

        public List<Sensor> getSensors() {
            return sensors;
        }

        public void setSensors(List<Sensor> sensors) {
            this.sensors = sensors;
        }

        public List<Actuator> getActuators() {
            return actuators;
        }

        public void setActuators(List<Actuator> actuators) {
            this.actuators = actuators;
        }

        @Override
        protected void mapModules() {
            // Estrategia: Consolidar cargas en mínimo número de nodos
            List<FogDevice> sortedDevices = sortDevicesByCapacity();
            Map<Integer, Double> deviceLoad = new HashMap<>();

            // Inicializar cargas
            for(FogDevice device : getFogDevices()) {
                deviceLoad.put(device.getId(), 0.0);
            }

            List<AppModule> modules = getApplication().getModules();

            for(AppModule module : modules) {
                FogDevice targetDevice = selectOptimalDevice(sortedDevices, deviceLoad, module);

                if(targetDevice != null) {
                    createModuleInstanceOnDevice(module, targetDevice);

                    // Actualizar carga estimada del dispositivo
                    double moduleLoad = estimateModuleLoad(module);
                    deviceLoad.put(targetDevice.getId(),
                            deviceLoad.get(targetDevice.getId()) + moduleLoad);

                    System.out.println("Energy Saving Policy: Consolidating " + module.getName() +
                            " on " + targetDevice.getName() +
                            " (Load: " + String.format("%.2f", deviceLoad.get(targetDevice.getId())) + ")");
                }
            }

            // Reportar nodos que pueden apagarse
            reportUnusedDevices(deviceLoad);
        }

        private List<FogDevice> sortDevicesByCapacity() {
            List<FogDevice> sorted = new ArrayList<>(getFogDevices());
            sorted.sort((d1, d2) ->
                    Long.compare(d2.getHost().getTotalMips(), d1.getHost().getTotalMips()));
            return sorted;
        }

        private FogDevice selectOptimalDevice(List<FogDevice> devices,
                                              Map<Integer, Double> deviceLoad,
                                              AppModule module) {
            double moduleLoad = estimateModuleLoad(module);

            // Intentar colocar en dispositivo ya utilizado si tiene capacidad
            for(FogDevice device : devices) {
                if(device.getName().equals("cloud")) continue; // Evitar cloud para ahorro energético

                double currentLoad = deviceLoad.get(device.getId());
                double totalCapacity = device.getHost().getTotalMips();

                if((currentLoad + moduleLoad) / totalCapacity <= ENERGY_THRESHOLD) {
                    return device;
                }
            }

            // Si no hay espacio, usar el primer dispositivo no utilizado
            for(FogDevice device : devices) {
                if(device.getName().equals("cloud")) continue;
                if(deviceLoad.get(device.getId()) == 0.0) {
                    return device;
                }
            }

            // Último recurso: usar cloud
            return getDeviceByName("cloud");
        }

        private double estimateModuleLoad(AppModule module) {
            // Estimación simple basada en RAM y CPU del módulo
            return module.getRam() * 0.1 + module.getMips() * 0.5;
        }

        private void reportUnusedDevices(Map<Integer, Double> deviceLoad) {
            System.out.println("\n=== ENERGY OPTIMIZATION REPORT ===");
            int activeDevices = 0;
            int idleDevices = 0;

            for(FogDevice device : getFogDevices()) {
                double load = deviceLoad.get(device.getId());
                if(load > 0) {
                    activeDevices++;
                    System.out.println("ACTIVE: " + device.getName() + " (Load: " +
                            String.format("%.2f", load) + ")");
                } else {
                    idleDevices++;
                    System.out.println("IDLE (Can sleep): " + device.getName());
                }
            }

            System.out.println("Active devices: " + activeDevices);
            System.out.println("Devices that can sleep: " + idleDevices);
            System.out.println("Energy saving potential: " +
                    String.format("%.1f", (idleDevices * 100.0) / getFogDevices().size()) + "%");
        }
    }
}


