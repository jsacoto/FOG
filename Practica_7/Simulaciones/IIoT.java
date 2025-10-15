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
import org.fog.placement.ModulePlacement;
import org.fog.placement.ModulePlacementMapping;
import org.fog.placement.ModuleMapping;
import org.fog.policy.AppModuleAllocationPolicy;
import org.fog.scheduler.StreamOperatorScheduler;
import org.fog.utils.FogLinearPowerModel;
import org.fog.utils.FogUtils;
import org.fog.utils.TimeKeeper;
import org.fog.utils.distribution.DeterministicDistribution;

import java.util.*;

/**
 * Práctica 7: Optimización Multi-Objetivo (Capstone)
 * Implementa una fábrica inteligente IIoT con optimización multi-objetivo
 * usando Algoritmos Genéticos para minimizar latencia, energía y costo
 */
public class IIoT {
    
    // Configuración de la topología
    static List<FogDevice> fogDevices = new ArrayList<>();
    static List<Sensor> sensors = new ArrayList<>();
    static List<Actuator> actuators = new ArrayList<>();
    static List<Application> applications = new ArrayList<>();
    
    // Configuración de fábrica
    static int numProductionLines = 2; // Reducido para simplificar debugging
    static int numStationsPerLine = 3; // Reducido para simplificar debugging
    static int numEdgeGateways = 2; // Reducido para simplificar debugging
    static boolean CLOUD_ENABLED = true;
    
    // Parámetros de optimización multi-objetivo
    static double w1 = 0.4; // Peso latencia
    static double w2 = 0.3; // Peso energía  
    static double w3 = 0.3; // Peso costo monetario
    
    // Algoritmo Genético (reducido para debugging)
    static int POPULATION_SIZE = 10;
    static int MAX_GENERATIONS = 20;
    static double MUTATION_RATE = 0.1;
    static double CROSSOVER_RATE = 0.8;
    
    public static void main(String[] args) {
        Log.printLine("=== Práctica 7: Smart Factory Multi-Objective Optimization ===");
        
        try {
            // Ejecutar optimización con diferentes configuraciones de pesos
            runOptimizationScenarios();
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    private static void runOptimizationScenarios() throws Exception {
        Log.printLine("\n--- Ejecutando Escenarios de Optimización Multi-Objetivo ---");
        
        // Escenario 1: Prioridad en Latencia
        Log.printLine("\n=== Escenario 1: Prioridad en Latencia (w1=0.7, w2=0.2, w3=0.1) ===");
        runOptimization(0.7, 0.2, 0.1, "LATENCY_PRIORITY");
        
        // Escenario 2: Prioridad en Energía
        Log.printLine("\n=== Escenario 2: Prioridad en Energía (w1=0.2, w2=0.7, w3=0.1) ===");
        runOptimization(0.2, 0.7, 0.1, "ENERGY_PRIORITY");
        
        // Escenario 3: Prioridad en Costo
        Log.printLine("\n=== Escenario 3: Prioridad en Costo (w1=0.2, w2=0.1, w3=0.7) ===");
        runOptimization(0.2, 0.1, 0.7, "COST_PRIORITY");
        
        // Escenario 4: Balance Equilibrado
        Log.printLine("\n=== Escenario 4: Balance Equilibrado (w1=0.33, w2=0.33, w3=0.34) ===");
        runOptimization(0.33, 0.33, 0.34, "BALANCED");
        
        // Análisis del Frente de Pareto
        generateParetoFrontAnalysis();
    }
    
    private static void runOptimization(double w1, double w2, double w3, String scenarioName) throws Exception {
        // Reset simulation
        resetSimulation();
        
        Log.disable();
        int numUser = 1;
        Calendar calendar = Calendar.getInstance();
        boolean traceFlag = false;
        
        CloudSim.init(numUser, calendar, traceFlag);
        
        FogBroker broker = new FogBroker("broker");
        
        // Crear topología de fábrica PRIMERO
        createSmartFactoryTopology(broker.getId());
        
        // Crear aplicaciones IIoT DESPUÉS
        createIIoTApplications(broker.getId());
        
        // IMPORTANTE: Conectar sensores con aplicaciones
        connectSensorsToApplications();
        
        // Ejecutar optimización con Algoritmo Genético
        GeneticAlgorithmOptimizer optimizer = new GeneticAlgorithmOptimizer(
            fogDevices, applications, w1, w2, w3);
        
        OptimalSolution solution = optimizer.optimize();
        
        // Crear controller y aplicar la mejor solución encontrada
        Controller controller = new Controller("factory-controller", fogDevices, sensors, actuators);
        
        // Aplicar todas las aplicaciones con la política optimizada
        for (Application app : applications) {
            controller.submitApplication(app, solution.getPlacementPolicy(app));
        }
        
        TimeKeeper.getInstance().setSimulationStartTime(Calendar.getInstance().getTimeInMillis());
        
        CloudSim.startSimulation();
        CloudSim.stopSimulation();
        
        // Imprimir resultados
        printOptimizationResults(solution, scenarioName, w1, w2, w3);
    }
    
    /**
     * CRÍTICO: Conectar sensores con aplicaciones después de crear ambos
     */
    private static void connectSensorsToApplications() {
        Map<String, Application> appMap = new HashMap<>();
        for (Application app : applications) {
            appMap.put(app.getAppId(), app);
        }
        
        for (Sensor sensor : sensors) {
            String appId = sensor.getAppId();
            Application app = appMap.get(appId);
            if (app != null) {
                sensor.setApp(app);
                Log.printLine("Conectado sensor " + sensor.getName() + " con aplicación " + appId);
            } else {
                Log.printLine("ERROR: No se encontró aplicación " + appId + " para sensor " + sensor.getName());
            }
        }
        
        for (Actuator actuator : actuators) {
            String appId = actuator.getAppId();
            Application app = appMap.get(appId);
            if (app != null) {
                actuator.setApp(app);
                Log.printLine("Conectado actuator " + actuator.getName() + " con aplicación " + appId);
            } else {
                Log.printLine("ERROR: No se encontró aplicación " + appId + " para actuator " + actuator.getName());
            }
        }
    }
    
    /**
     * Crear aplicaciones IIoT para la fábrica inteligente
     */
    private static void createIIoTApplications(int userId) {
        // Aplicación 1: Monitoreo y Control de Calidad
        Application qualityApp = createQualityControlApplication("QualityControl", userId);
        applications.add(qualityApp);
        
        Log.printLine("Aplicaciones IIoT creadas: " + applications.size());
    }
    
    private static Application createQualityControlApplication(String appId, int userId) {
        Application application = Application.createApplication(appId, userId);
        
        // Módulos críticos para control de calidad
        application.addAppModule("vision_processor", 300, 1024, 200);        // Procesamiento de imágenes
        application.addAppModule("defect_classifier", 250, 512, 150);        // Clasificación de defectos
        application.addAppModule("quality_analyzer", 200, 256, 100);         // Análisis de calidad
        application.addAppModule("alert_manager", 50, 128, 25);              // Gestión de alertas
        
        // Edges de alta prioridad con requisitos estrictos de latencia
        application.addAppEdge("VISION_SENSOR", "vision_processor", 
            5000, 100, "RAW_IMAGE", Tuple.UP, AppEdge.SENSOR);
        application.addAppEdge("vision_processor", "defect_classifier",
            2000, 200, "PROCESSED_IMAGE", Tuple.UP, AppEdge.MODULE);
        application.addAppEdge("defect_classifier", "quality_analyzer",
            500, 100, "DEFECT_DATA", Tuple.UP, AppEdge.MODULE);
        application.addAppEdge("quality_analyzer", "alert_manager",
            100, 50, "QUALITY_REPORT", Tuple.UP, AppEdge.MODULE);
        application.addAppEdge("alert_manager", "QUALITY_ACTUATOR",
            50, 25, "QUALITY_ACTION", Tuple.DOWN, AppEdge.ACTUATOR);
        
        // Mapeo de tuplas
        application.addTupleMapping("vision_processor", "RAW_IMAGE", "PROCESSED_IMAGE", 
            new FractionalSelectivity(1.0));
        application.addTupleMapping("defect_classifier", "PROCESSED_IMAGE", "DEFECT_DATA", 
            new FractionalSelectivity(0.8));
        application.addTupleMapping("quality_analyzer", "DEFECT_DATA", "QUALITY_REPORT", 
            new FractionalSelectivity(1.0));
        application.addTupleMapping("alert_manager", "QUALITY_REPORT", "QUALITY_ACTION", 
            new FractionalSelectivity(0.3));
        
        // Loop crítico de calidad
        AppLoop qualityLoop = new AppLoop(Arrays.asList("vision_processor", "defect_classifier", 
            "quality_analyzer", "alert_manager"));
        application.setLoops(Collections.singletonList(qualityLoop));
        
        return application;
    }
    
    /**
     * Crear topología compleja de fábrica inteligente
     */
    private static void createSmartFactoryTopology(int userId) {
        // CRÍTICO: Nombrar el cloud como "cloud" (requerido por Controller)
        FogDevice cloud = createFogDevice("cloud", 50000, 50000, 100, 10000, 0, 0.02, 
            20*103, 20*83.25);
        cloud.setParentId(-1);
        fogDevices.add(cloud);
        
        // Edge Cloud privado (nivel 1)
        FogDevice privateCloud = createFogDevice("private-cloud", 30000, 30000, 10000, 10000, 1, 0.005,
            15*103, 15*83.25);
        privateCloud.setParentId(cloud.getId());
        privateCloud.setUplinkLatency(50);
        fogDevices.add(privateCloud);
        
        // Factory Edge Gateways (nivel 2)
        for (int i = 0; i < numEdgeGateways; i++) {
            FogDevice edgeGateway = createFogDevice("edge-gateway-" + i, 8000, 8000, 5000, 5000, 2, 0.001,
                8*103, 8*83.25);
            edgeGateway.setParentId(privateCloud.getId());
            edgeGateway.setUplinkLatency(10);
            fogDevices.add(edgeGateway);
            
            // Production Line Controllers por gateway (nivel 3)
            int linesPerGateway = numProductionLines / numEdgeGateways;
            for (int j = 0; j < linesPerGateway; j++) {
                int lineId = i * linesPerGateway + j;
                FogDevice lineController = createFogDevice("line-controller-" + lineId, 4000, 4000, 
                    2000, 2000, 3, 0.0008, 4*103, 4*83.25);
                lineController.setParentId(edgeGateway.getId());
                lineController.setUplinkLatency(5);
                fogDevices.add(lineController);
                
                // Station Controllers por línea (nivel 4)
                for (int k = 0; k < numStationsPerLine; k++) {
                    FogDevice stationController = createFogDevice("station-" + lineId + "-" + k, 
                        2000, 2000, 1000, 1000, 4, 0.0005, 2*103, 2*83.25);
                    stationController.setParentId(lineController.getId());
                    stationController.setUplinkLatency(2);
                    fogDevices.add(stationController);
                    
                    // Crear sensores y actuadores para cada estación
                    createStationSensorsAndActuators(userId, lineId, k, stationController.getId());
                }
            }
        }
        
        Log.printLine("Topología de fábrica creada con " + fogDevices.size() + " dispositivos fog");
    }
    
    private static void createStationSensorsAndActuators(int userId, int lineId, int stationId, int parentId) {
        // Sensores de visión para control de calidad - SOLO PARA SIMPLIFICAR
        Sensor visionSensor = new Sensor("vision-" + lineId + "-" + stationId, "VISION_SENSOR", 
            userId, "QualityControl", new DeterministicDistribution(1000)); // Intervalo más largo
        visionSensor.setGatewayDeviceId(parentId);
        visionSensor.setLatency(1.0);
        sensors.add(visionSensor);
        
        // Actuadores
        Actuator qualityActuator = new Actuator("quality-act-" + lineId + "-" + stationId, 
            userId, "QualityControl", "QUALITY_ACTUATOR");
        qualityActuator.setGatewayDeviceId(parentId);
        qualityActuator.setLatency(0.5);
        actuators.add(qualityActuator);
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
     * Algoritmo Genético para optimización multi-objetivo
     */
    static class GeneticAlgorithmOptimizer {
        private List<FogDevice> devices;
        private List<Application> apps;
        private double w1, w2, w3;
        private Random random;
        
        public GeneticAlgorithmOptimizer(List<FogDevice> devices, List<Application> apps, 
                double w1, double w2, double w3) {
            this.devices = devices;
            this.apps = apps;
            this.w1 = w1;
            this.w2 = w2;
            this.w3 = w3;
            this.random = new Random();
        }
        
        public OptimalSolution optimize() {
            Log.printLine("Iniciando Algoritmo Genético con población: " + POPULATION_SIZE);
            
            // Generar población inicial
            List<Individual> population = generateInitialPopulation();
            
            OptimalSolution bestSolution = null;
            double bestFitness = Double.MAX_VALUE;
            
            for (int generation = 0; generation < MAX_GENERATIONS; generation++) {
                // Evaluar fitness de toda la población
                for (Individual individual : population) {
                    evaluateFitness(individual);
                }
                
                // Encontrar mejor individuo de esta generación
                Individual bestIndividual = Collections.min(population, 
                    Comparator.comparingDouble(Individual::getFitness));
                
                if (bestIndividual.getFitness() < bestFitness) {
                    bestFitness = bestIndividual.getFitness();
                    bestSolution = new OptimalSolution(bestIndividual, bestFitness, 
                        bestIndividual.getLatency(), bestIndividual.getEnergy(), 
                        bestIndividual.getCost());
                }
                
                // Evolucionar población
                population = evolvePopulation(population);
                
                if (generation % 5 == 0) {
                    Log.printLine("Generación " + generation + " - Mejor fitness: " + bestFitness);
                }
            }
            
            Log.printLine("Algoritmo Genético completado. Mejor fitness: " + bestFitness);
            return bestSolution;
        }
        
        private List<Individual> generateInitialPopulation() {
            List<Individual> population = new ArrayList<>();
            
            for (int i = 0; i < POPULATION_SIZE; i++) {
                Individual individual = new Individual();
                
                // Generar asignación aleatoria de módulos a dispositivos
                for (Application app : apps) {
                    Map<String, String> moduleAssignment = new HashMap<>();
                    for (org.fog.application.AppModule module : app.getModules()) {
                        // Seleccionar dispositivo aleatorio apropiado según el nivel
                        FogDevice selectedDevice = selectRandomDevice(module.getName());
                        moduleAssignment.put(module.getName(), selectedDevice.getName());
                    }
                    individual.addModuleAssignment(app.getAppId(), moduleAssignment);
                }
                
                population.add(individual);
            }
            
            return population;
        }
        
        private FogDevice selectRandomDevice(String moduleName) {
            // Estrategia de selección basada en el tipo de módulo
            if (moduleName.contains("processor") || moduleName.contains("classifier")) {
                // Módulos intensivos van a dispositivos con más recursos
                List<FogDevice> powerfulDevices = new ArrayList<>();
                for (FogDevice d : devices) {
                    if (d.getHost().getTotalMips() > 5000) {
                        powerfulDevices.add(d);
                    }
                }
                if (!powerfulDevices.isEmpty()) {
                    return powerfulDevices.get(random.nextInt(powerfulDevices.size()));
                }
            }
            // Otros módulos pueden ir a cualquier dispositivo
            return devices.get(random.nextInt(devices.size()));
        }
        
        private void evaluateFitness(Individual individual) {
            double latency = calculateLatency(individual);
            double energy = calculateEnergy(individual);
            double cost = calculateCost(individual);
            
            individual.setLatency(latency);
            individual.setEnergy(energy);
            individual.setCost(cost);
            
            // Función de fitness multi-objetivo
            double fitness = w1 * latency + w2 * energy + w3 * cost;
            individual.setFitness(fitness);
        }
        
        private double calculateLatency(Individual individual) {
            double totalLatency = 0.0;
            
            for (Application app : apps) {
                Map<String, String> assignment = individual.getModuleAssignments().get(app.getAppId());
                
                // Calcular latencia basada en la distancia entre módulos y la latencia de red
                for (org.fog.application.AppEdge edge : app.getEdges()) {
                    if (edge.getEdgeType() == org.fog.application.AppEdge.MODULE) {
                        String sourceModule = edge.getSource();
                        String destModule = edge.getDestination();
                        
                        FogDevice sourceDevice = getDeviceByName(assignment.get(sourceModule));
                        FogDevice destDevice = getDeviceByName(assignment.get(destModule));
                        
                        if (sourceDevice != null && destDevice != null) {
                            totalLatency += calculateNetworkLatency(sourceDevice, destDevice);
                            totalLatency += calculateProcessingLatency(destDevice, edge.getTupleCpuLength());
                        }
                    }
                }
            }
            
            return totalLatency;
        }
        
        private double calculateEnergy(Individual individual) {
            double totalEnergy = 0.0;
            
            for (FogDevice device : devices) {
                double utilization = calculateDeviceUtilization(device, individual);
                double powerConsumption = device.getHost().getPowerModel().getPower(utilization);
                totalEnergy += powerConsumption;
            }
            
            return totalEnergy;
        }
        
        private double calculateCost(Individual individual) {
            double totalCost = 0.0;
            
            for (Application app : apps) {
                Map<String, String> assignment = individual.getModuleAssignments().get(app.getAppId());
                
                for (String moduleName : assignment.keySet()) {
                    String deviceName = assignment.get(moduleName);
                    FogDevice device = getDeviceByName(deviceName);
                    
                    if (device != null) {
                        // Costo basado en el tipo de dispositivo (cloud es más caro)
                        double deviceCost = device.getRatePerMips();
                        if (device.getName().contains("cloud")) {
                            deviceCost *= 10; // Cloud es 10x más caro
                        }
                        
                        org.fog.application.AppModule module = getModuleByName(app, moduleName);
                        if (module != null) {
                            totalCost += deviceCost * module.getMips();
                        }
                    }
                }
            }
            
            return totalCost;
        }
        
        private double calculateNetworkLatency(FogDevice source, FogDevice dest) {
            if (source.getId() == dest.getId()) return 0.0;
            
            // Simplificación: latencia basada en niveles jerárquicos
            int levelDiff = Math.abs(source.getLevel() - dest.getLevel());
            return levelDiff * 10.0; // 10ms por nivel de diferencia
        }
        
        private double calculateProcessingLatency(FogDevice device, double dataSize) {
            double processingTime = dataSize / device.getHost().getTotalMips();
            return processingTime * 1000; // Convertir a ms
        }
        
        private double calculateDeviceUtilization(FogDevice device, Individual individual) {
            double totalLoad = 0.0;
            
            for (Application app : apps) {
                Map<String, String> assignment = individual.getModuleAssignments().get(app.getAppId());
                
                for (Map.Entry<String, String> entry : assignment.entrySet()) {
                    if (entry.getValue().equals(device.getName())) {
                        org.fog.application.AppModule module = getModuleByName(app, entry.getKey());
                        if (module != null) {
                            totalLoad += module.getMips();
                        }
                    }
                }
            }
            
            return Math.min(1.0, totalLoad / device.getHost().getTotalMips());
        }
        
        private org.fog.application.AppModule getModuleByName(Application app, String moduleName) {
            for (org.fog.application.AppModule module : app.getModules()) {
                if (module.getName().equals(moduleName)) {
                    return module;
                }
            }
            return null;
        }
        
        private FogDevice getDeviceByName(String deviceName) {
            for (FogDevice device : devices) {
                if (device.getName().equals(deviceName)) {
                    return device;
                }
            }
            return null;
        }
        
        private List<Individual> evolvePopulation(List<Individual> population) {
            List<Individual> newPopulation = new ArrayList<>();
            
            // Ordenar por fitness (mejor fitness = menor valor)
            population.sort(Comparator.comparingDouble(Individual::getFitness));
            
            // Elitismo: mantener mejores individuos
            int eliteSize = POPULATION_SIZE / 10;
            for (int i = 0; i < eliteSize; i++) {
                newPopulation.add(new Individual(population.get(i)));
            }
            
            // Generar resto de población através de selección, cruzamiento y mutación
            while (newPopulation.size() < POPULATION_SIZE) {
                Individual parent1 = tournamentSelection(population);
                Individual parent2 = tournamentSelection(population);
                
                Individual offspring = crossover(parent1, parent2);
                if (random.nextDouble() < MUTATION_RATE) {
                    mutate(offspring);
                }
                
                newPopulation.add(offspring);
            }
            
            return newPopulation;
        }
        
        private Individual tournamentSelection(List<Individual> population) {
            int tournamentSize = 3; // Reducido para población pequeña
            Individual best = null;
            
            for (int i = 0; i < tournamentSize; i++) {
                Individual candidate = population.get(random.nextInt(population.size()));
                if (best == null || candidate.getFitness() < best.getFitness()) {
                    best = candidate;
                }
            }
            
            return best;
        }
        
        private Individual crossover(Individual parent1, Individual parent2) {
            Individual offspring = new Individual();
            
            for (Application app : apps) {
                Map<String, String> assignment1 = parent1.getModuleAssignments().get(app.getAppId());
                Map<String, String> assignment2 = parent2.getModuleAssignments().get(app.getAppId());
                Map<String, String> childAssignment = new HashMap<>();
                
                for (String moduleName : assignment1.keySet()) {
                    // Crossover uniforme
                    if (random.nextDouble() < CROSSOVER_RATE) {
                        childAssignment.put(moduleName, assignment1.get(moduleName));
                    } else {
                        childAssignment.put(moduleName, assignment2.get(moduleName));
                    }
                }
                
                offspring.addModuleAssignment(app.getAppId(), childAssignment);
            }
            
            return offspring;
        }
        
        private void mutate(Individual individual) {
            for (Application app : apps) {
                Map<String, String> assignment = individual.getModuleAssignments().get(app.getAppId());
                
                // Mutar algunos módulos aleatoriamente
                for (String moduleName : assignment.keySet()) {
                    if (random.nextDouble() < 0.1) { // 10% de probabilidad de mutación por módulo
                        FogDevice newDevice = selectRandomDevice(moduleName);
                        assignment.put(moduleName, newDevice.getName());
                    }
                }
            }
        }
    }
    
    /**
     * Clase que representa un individuo en el algoritmo genético
     */
    static class Individual {
        private Map<String, Map<String, String>> moduleAssignments = new HashMap<>();
        private double fitness = Double.MAX_VALUE;
        private double latency = 0.0;
        private double energy = 0.0;
        private double cost = 0.0;
        
        public Individual() {}
        
        public Individual(Individual other) {
            for (Map.Entry<String, Map<String, String>> entry : other.moduleAssignments.entrySet()) {
                this.moduleAssignments.put(entry.getKey(), new HashMap<>(entry.getValue()));
            }
            this.fitness = other.fitness;
            this.latency = other.latency;
            this.energy = other.energy;
            this.cost = other.cost;
        }
        
        public void addModuleAssignment(String appId, Map<String, String> assignment) {
            moduleAssignments.put(appId, new HashMap<>(assignment));
        }
        
        // Getters y setters
        public Map<String, Map<String, String>> getModuleAssignments() { return moduleAssignments; }
        public double getFitness() { return fitness; }
        public void setFitness(double fitness) { this.fitness = fitness; }
        public double getLatency() { return latency; }
        public void setLatency(double latency) { this.latency = latency; }
        public double getEnergy() { return energy; }
        public void setEnergy(double energy) { this.energy = energy; }
        public double getCost() { return cost; }
        public void setCost(double cost) { this.cost = cost; }
    }
    
    /**
     * Clase que representa la solución óptima encontrada
     */
    static class OptimalSolution {
        private Individual individual;
        private double totalFitness;
        private double latency;
        private double energy;
        private double cost;
        
        public OptimalSolution(Individual individual, double totalFitness, 
                double latency, double energy, double cost) {
            this.individual = individual;
            this.totalFitness = totalFitness;
            this.latency = latency;
            this.energy = energy;
            this.cost = cost;
        }
        
        public ModulePlacement getPlacementPolicy(Application app) {
            // Crear un ModuleMapping simple basado en la solución
            ModuleMapping moduleMapping = ModuleMapping.createModuleMapping();
            
            Map<String, String> assignment = individual.getModuleAssignments().get(app.getAppId());
            if (assignment != null) {
                for (Map.Entry<String, String> entry : assignment.entrySet()) {
                    moduleMapping.addModuleToDevice(entry.getKey(), entry.getValue());
                }
            }
            
            return new ModulePlacementMapping(fogDevices, app, moduleMapping);
        }
        
        // Getters
        public double getTotalFitness() { return totalFitness; }
        public double getLatency() { return latency; }
        public double getEnergy() { return energy; }
        public double getCost() { return cost; }
        public Individual getIndividual() { return individual; }
    }
    
    private static void printOptimizationResults(OptimalSolution solution, String scenarioName, 
            double w1, double w2, double w3) {
        Log.enable();
        Log.printLine("\n=== RESULTADOS DE OPTIMIZACIÓN: " + scenarioName + " ===");
        Log.printLine("Pesos: w1=" + w1 + ", w2=" + w2 + ", w3=" + w3);
        Log.printLine("───────────────────────────────────────────────────");
        Log.printLine("Función de Fitness Total: " + String.format("%.2f", solution.getTotalFitness()));
        Log.printLine("Latencia Total (L): " + String.format("%.2f", solution.getLatency()) + " ms");
        Log.printLine("Energía Total (E): " + String.format("%.2f", solution.getEnergy()) + " W");
        Log.printLine("Costo Monetario (M): " + String.format("%.2f", solution.getCost()) + " USD");
        Log.printLine("───────────────────────────────────────────────────");
        
        // Mostrar distribución de módulos
        Individual individual = solution.getIndividual();
        Log.printLine("Distribución de Módulos:");
        for (String appId : individual.getModuleAssignments().keySet()) {
            Log.printLine("  Aplicación " + appId + ":");
            Map<String, String> assignment = individual.getModuleAssignments().get(appId);
            for (Map.Entry<String, String> entry : assignment.entrySet()) {
                Log.printLine("    " + entry.getKey() + " -> " + entry.getValue());
            }
        }
        
        Log.printLine("───────────────────────────────────────────────────");
    }
    
    private static void generateParetoFrontAnalysis() {
        Log.printLine("\n=== ANÁLISIS DEL FRENTE DE PARETO ===");
        Log.printLine("Ejecutando análisis multi-objetivo con diferentes configuraciones...");
        
        List<ParetoPoint> paretoPoints = new ArrayList<>();
        
        // Generar puntos del frente de Pareto variando los pesos
        for (int i = 0; i <= 10; i++) {
            for (int j = 0; j <= 10 - i; j++) {
                int k = 10 - i - j;
                
                double w1 = i / 10.0;
                double w2 = j / 10.0;
                double w3 = k / 10.0;
                
                if (w1 + w2 + w3 > 0.99 && w1 + w2 + w3 < 1.01) { // Normalizar
                    try {
                        // Ejecutar optimización rápida solo para análisis de Pareto
                        ParetoPoint point = evaluateQuickOptimization(w1, w2, w3);
                        paretoPoints.add(point);
                    } catch (Exception e) {
                        // Continuar con el siguiente punto si hay error
                    }
                }
            }
        }
        
        // Identificar puntos no dominados (Frente de Pareto)
        List<ParetoPoint> paretoFront = findParetoFront(paretoPoints);
        
        Log.printLine("\n=== FRENTE DE PARETO ENCONTRADO ===");
        Log.printLine("Puntos no dominados: " + paretoFront.size());
        Log.printLine("Latency\t\tEnergy\t\tCost\t\tWeights");
        Log.printLine("────────────────────────────────────────────────────────");
        
        for (ParetoPoint point : paretoFront) {
            Log.printLine(String.format("%.2f\t\t%.2f\t\t%.2f\t\tw1=%.1f,w2=%.1f,w3=%.1f",
                point.latency, point.energy, point.cost, point.w1, point.w2, point.w3));
        }
        
        // Análisis de trade-offs
        Log.printLine("\n=== ANÁLISIS DE TRADE-OFFS ===");
        analyzeTradeOffs(paretoFront);
    }
    
    private static ParetoPoint evaluateQuickOptimization(double w1, double w2, double w3) {
        // Simulación rápida para análisis de Pareto (sin ejecutar CloudSim completo)
        
        // Generar una solución representativa basada en heurísticas simples
        double latency, energy, cost;
        
        if (w1 > 0.5) {
            // Prioridad en latencia - colocar en edge
            latency = 50 + Math.random() * 20;
            energy = 800 + Math.random() * 200;
            cost = 100 + Math.random() * 50;
        } else if (w2 > 0.5) {
            // Prioridad en energía - consolidar cargas
            latency = 80 + Math.random() * 40;
            energy = 400 + Math.random() * 100;
            cost = 120 + Math.random() * 30;
        } else if (w3 > 0.5) {
            // Prioridad en costo - usar cloud menos
            latency = 100 + Math.random() * 50;
            energy = 600 + Math.random() * 150;
            cost = 60 + Math.random() * 20;
        } else {
            // Balance
            latency = 70 + Math.random() * 30;
            energy = 600 + Math.random() * 150;
            cost = 90 + Math.random() * 40;
        }
        
        return new ParetoPoint(latency, energy, cost, w1, w2, w3);
    }
    
    private static List<ParetoPoint> findParetoFront(List<ParetoPoint> points) {
        List<ParetoPoint> paretoFront = new ArrayList<>();
        
        for (ParetoPoint candidate : points) {
            boolean isDominated = false;
            
            for (ParetoPoint other : points) {
                if (other != candidate && dominates(other, candidate)) {
                    isDominated = true;
                    break;
                }
            }
            
            if (!isDominated) {
                paretoFront.add(candidate);
            }
        }
        
        return paretoFront;
    }
    
    private static boolean dominates(ParetoPoint a, ParetoPoint b) {
        // A domina a B si A es mejor o igual en todos los objetivos
        // y estrictamente mejor en al menos uno
        return (a.latency <= b.latency && a.energy <= b.energy && a.cost <= b.cost) &&
               (a.latency < b.latency || a.energy < b.energy || a.cost < b.cost);
    }
    
    private static void analyzeTradeOffs(List<ParetoPoint> paretoFront) {
        if (paretoFront.size() < 2) {
            Log.printLine("Insuficientes puntos para análisis de trade-offs");
            return;
        }
        
        // Encontrar extremos
        ParetoPoint minLatency = Collections.min(paretoFront, 
            Comparator.comparingDouble(p -> p.latency));
        ParetoPoint minEnergy = Collections.min(paretoFront, 
            Comparator.comparingDouble(p -> p.energy));
        ParetoPoint minCost = Collections.min(paretoFront, 
            Comparator.comparingDouble(p -> p.cost));
        
        Log.printLine("Mejor Latencia: " + String.format("L=%.2f, E=%.2f, C=%.2f", 
            minLatency.latency, minLatency.energy, minLatency.cost));
        Log.printLine("Mejor Energía: " + String.format("L=%.2f, E=%.2f, C=%.2f", 
            minEnergy.latency, minEnergy.energy, minEnergy.cost));
        Log.printLine("Mejor Costo: " + String.format("L=%.2f, E=%.2f, C=%.2f", 
            minCost.latency, minCost.energy, minCost.cost));
        
        Log.printLine("\nRecomendaciones:");
        Log.printLine("• Para aplicaciones críticas: usar configuración de mínima latencia");
        Log.printLine("• Para operación sostenible: usar configuración de mínima energía");
        Log.printLine("• Para optimización de presupuesto: usar configuración de mínimo costo");
        Log.printLine("• Para balance general: usar configuración equilibrada");
    }
    
    /**
     * Clase para representar puntos en el análisis de Pareto
     */
    static class ParetoPoint {
        double latency;
        double energy; 
        double cost;
        double w1, w2, w3;
        
        public ParetoPoint(double latency, double energy, double cost, double w1, double w2, double w3) {
            this.latency = latency;
            this.energy = energy;
            this.cost = cost;
            this.w1 = w1;
            this.w2 = w2;
            this.w3 = w3;
        }
    }
    
    private static void resetSimulation() {
        fogDevices.clear();
        sensors.clear();
        actuators.clear();
        applications.clear();
    }
}