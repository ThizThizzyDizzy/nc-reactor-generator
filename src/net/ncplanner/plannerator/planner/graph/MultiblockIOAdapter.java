package net.ncplanner.plannerator.planner.graph;
import com.thizthizzydizzy.dizzyengine.graphics.image.Color;
import com.thizthizzydizzy.dizzyengine.graphics.image.Image;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.ncplanner.plannerator.multiblock.Multiblock;
import net.ncplanner.plannerator.multiblock.overhaul.condenser.OverhaulCondenser;
import net.ncplanner.plannerator.multiblock.overhaul.distiller.OverhaulDistiller;
import net.ncplanner.plannerator.multiblock.overhaul.electrolyzer.OverhaulElectrolyzer;
import net.ncplanner.plannerator.multiblock.overhaul.fissionmsr.OverhaulMSR;
import net.ncplanner.plannerator.multiblock.overhaul.fissionpbr.OverhaulPBR;
import net.ncplanner.plannerator.multiblock.overhaul.fissionsfr.OverhaulSFR;
import net.ncplanner.plannerator.multiblock.overhaul.heatexchanger.OverhaulHeatExchanger;
import net.ncplanner.plannerator.multiblock.overhaul.heatexchanger.TubeNetwork;
import net.ncplanner.plannerator.multiblock.overhaul.turbine.OverhaulTurbine;
import net.ncplanner.plannerator.ncpf.NCPFConfigurationContainer;
import net.ncplanner.plannerator.ncpf.NCPFElement;
import net.ncplanner.plannerator.ncpf.NCPFElementStack;
import net.ncplanner.plannerator.ncpf.configuration.NCPFConfiguration;
import net.ncplanner.plannerator.ncpf.element.NCPFElementDefinition;
import net.ncplanner.plannerator.ncpf.element.NCPFLegacyFluidElement;
import net.ncplanner.plannerator.ncpf.element.NCPFLegacyItemElement;
import net.ncplanner.plannerator.ncpf.element.NCPFLegacyRecipeElement;
import net.ncplanner.plannerator.ncpf.element.NCPFListElement;
import net.ncplanner.plannerator.ncpf.element.NCPFOredictElement;
import net.ncplanner.plannerator.planner.ncpf.module.DisplayNameModule;
/**
 * Pluggable adapter that exposes a {@link Multiblock}'s inputs, outputs, and stat evaluation
 * to the processing graph.
 */
public interface MultiblockIOAdapter<T extends Multiblock>{
    void populatePorts(T multiblock, GraphNode node);
    void evaluate(T multiblock, GraphNode node, Map<String, Double> linkedInputRates);
    Map<Class<? extends Multiblock>, MultiblockIOAdapter<?>> REGISTRY = new LinkedHashMap<>();
    static <T extends Multiblock> void register(Class<T> type, MultiblockIOAdapter<T> adapter){
        REGISTRY.put(type, adapter);
    }
    @SuppressWarnings("unchecked")
    static <T extends Multiblock> MultiblockIOAdapter<T> forMultiblock(T multiblock){
        if(multiblock==null)return (MultiblockIOAdapter<T>)DEFAULT_ADAPTER;
        ensureDefaultsRegistered();
        MultiblockIOAdapter<?> exact = REGISTRY.get(multiblock.getClass());
        if(exact!=null)return (MultiblockIOAdapter<T>)exact;
        for(Map.Entry<Class<? extends Multiblock>, MultiblockIOAdapter<?>> entry : REGISTRY.entrySet()){
            if(entry.getKey().isInstance(multiblock))return (MultiblockIOAdapter<T>)entry.getValue();
        }
        return (MultiblockIOAdapter<T>)DEFAULT_ADAPTER;
    }
    MultiblockIOAdapter<Multiblock> DEFAULT_ADAPTER = new MultiblockIOAdapter<Multiblock>(){
        @Override
        public void populatePorts(Multiblock multiblock, GraphNode node){
            node.inputPorts.clear();
            node.outputPorts.clear();
        }
        @Override
        public void evaluate(Multiblock multiblock, GraphNode node, Map<String, Double> linkedInputRates){
            if(!multiblock.isCalculated())multiblock.recalculate();
            node.overallStatus = NodePort.Status.UNLINKED;
        }
    };
    private static Collection<NCPFConfiguration> graphConfigurations(NCPFConfigurationContainer container){
        // Underhaul reuses Overhaul's item IDs with different metadata assignments.
        Collection<NCPFConfiguration> configs = container.configurations.values();
        if(!container.configurations.containsKey("nuclearcraft:underhaul_sfr")
                ||configs.stream().noneMatch(cfg -> cfg.name!=null&&cfg.name.startsWith("nuclearcraft:overhaul_")))return configs;
        return configs.stream().filter(cfg -> !"nuclearcraft:underhaul_sfr".equals(cfg.name)).toList();
    }
    final class LookupCache{
        static volatile NCPFConfigurationContainer container = null;
        static final Map<String, String> displayNames = new java.util.concurrent.ConcurrentHashMap<>();
        static final Map<String, java.util.Optional<Image>> textures = new java.util.concurrent.ConcurrentHashMap<>();
        static void ensureFor(NCPFConfigurationContainer c){
            if(container!=c){
                container = c;
                displayNames.clear();
                textures.clear();
            }
        }
    }
    static Image findElementTexture(NCPFConfigurationContainer container, NCPFElementDefinition def, Image fallback){
        if(container!=null&&def!=null){
            LookupCache.ensureFor(container);
            String key = def.type+"|"+def.toString();
            java.util.Optional<Image> cached = LookupCache.textures.get(key);
            if(cached!=null)return cached.orElse(fallback);
            Image found = null;
            for(NCPFConfiguration cfg : graphConfigurations(container)){
                NCPFElement elem = cfg.tryFindElementDetails(def);
                if(elem!=null&&elem.getTexture()!=null){
                    found = elem.getTexture();
                    break;
                }
            }
            LookupCache.textures.put(key, java.util.Optional.ofNullable(found));
            return found!=null?found:fallback;
        }
        return fallback;
    }
    static String findElementDisplayName(NCPFConfigurationContainer container, NCPFElementDefinition def){
        if(def==null)return "";
        if(container!=null){
            LookupCache.ensureFor(container);
            String key = def.type+"|"+def.toString();
            String cached = LookupCache.displayNames.get(key);
            if(cached!=null)return cached;
            String resolved = null;
            for(NCPFConfiguration cfg : graphConfigurations(container)){
                NCPFElement elem = cfg.tryFindElementDetails(def);
                if(elem!=null){
                    DisplayNameModule dnMod = elem.getModule(DisplayNameModule::new);
                    if(dnMod!=null&&dnMod.displayName!=null&&!dnMod.displayName.isEmpty()){
                        resolved = dnMod.displayName;
                        break;
                    }
                }
            }
            if(resolved==null)resolved = formatElementName(def);
            LookupCache.displayNames.put(key, resolved);
            return resolved;
        }
        return formatElementName(def);
    }
    static String formatElementName(NCPFElementDefinition def){
        if(def instanceof NCPFLegacyItemElement){
            NCPFLegacyItemElement item = (NCPFLegacyItemElement)def;
            String ncName = formatNuclearCraftItem(item.name, item.metadata);
            if(ncName!=null)return ncName;
        }
        return formatFluidName(def);
    }
    static String formatNuclearCraftItem(String name, Integer meta){
        if(name==null||meta==null||!name.startsWith("nuclearcraft:"))return null;
        String id = name.substring("nuclearcraft:".length());
        String[] ingotMaterials = {
            "Copper", "Tin", "Lead", "Thorium", "Uranium", "Boron", "Lithium", "Magnesium",
            "Graphite", "Beryllium", "Zirconium", "Manganese", "Aluminum", "Silver",
            "Manganese Oxide", "Manganese Dioxide"
        };
        switch(id){
            case "ingot":
                return (meta>=0&&meta<ingotMaterials.length)?ingotMaterials[meta]+" Ingot":null;
            case "dust":
                return (meta>=0&&meta<ingotMaterials.length)?ingotMaterials[meta]+" Dust":null;
            case "ingot_block":
                return (meta>=0&&meta<ingotMaterials.length)?ingotMaterials[meta]+" Block":null;
            case "ore":
                return (meta>=0&&meta<ingotMaterials.length)?ingotMaterials[meta]+" Ore":null;
            case "alloy":{
                String[] alloys = {
                    "Bronze", "Tough Alloy", "Hard Carbon Alloy", "Magnesium Diboride Alloy",
                    "Lithium Manganese Dioxide Alloy", "Steel", "Ferroboron Alloy", "Shibuichi Alloy",
                    "Tin Silver Alloy", "Lead Platinum Alloy", "Extreme Alloy", "Thermoconducting Alloy",
                    "Zircaloy", "Silicon Carbide", "SiC-SiC CMC", "HSLA Steel"
                };
                return (meta>=0&&meta<alloys.length)?alloys[meta]:null;
            }
            case "gem":{
                String[] gems = {
                    "Rhodochrosite", "Boron Nitride", "Fluorite", "Villiaumite",
                    "Carobbiite", "Boron Arsenide", "Silicon"
                };
                return (meta>=0&&meta<gems.length)?gems[meta]:null;
            }
            case "fission_dust":{
                String[] fd = {
                    "Bismuth Dust", "Radium Dust", "Polonium Dust", "TBP Dust",
                    "Protactinium-233 Dust", "Strontium-90 Dust", "Ruthenium-106 Dust",
                    "Caesium-137 Dust", "Promethium-147 Dust", "Europium-155 Dust"
                };
                return (meta>=0&&meta<fd.length)?fd[meta]:null;
            }
            case "part":{
                String[] parts = {
                    "Basic Plating", "Advanced Plating", "DU Plating", "Elite Plating",
                    "Copper Solenoid", "Magnesium Diboride Solenoid", "Bioplastic", "Servo",
                    "Motor", "Actuator", "Chassis", "Empty Frame", "Steel Frame",
                    "Empty Heat Sink", "Sintered Steel", "Pyrolytic Carbon"
                };
                return (meta>=0&&meta<parts.length)?parts[meta]:null;
            }
        }
        if(id.startsWith("fuel_")||id.startsWith("depleted_fuel_")||id.startsWith("pellet_")){
            boolean depleted = id.startsWith("depleted_fuel_");
            boolean pellet = id.startsWith("pellet_");
            String family = depleted?id.substring("depleted_fuel_".length()):(pellet?id.substring("pellet_".length()):id.substring("fuel_".length()));
            String[] fuels = null;
            switch(family){
                case "thorium": fuels = new String[]{"TBU"}; break;
                case "uranium": fuels = new String[]{"LEU-233", "HEU-233", "LEU-235", "HEU-235"}; break;
                case "neptunium": fuels = new String[]{"LEN-236", "HEN-236"}; break;
                case "plutonium": fuels = new String[]{"LEP-239", "HEP-239", "LEP-241", "HEP-241"}; break;
                case "mixed": fuels = new String[]{"MIX-239", "MIX-241"}; break;
                case "americium": fuels = new String[]{"LEA-242", "HEA-242"}; break;
                case "curium": fuels = new String[]{"LECm-243", "HECm-243", "LECm-245", "HECm-245", "LECm-247", "HECm-247"}; break;
                case "berkelium": fuels = new String[]{"LEB-248", "HEB-248"}; break;
                case "californium": fuels = new String[]{"LECf-249", "HECf-249", "LECf-251", "HECf-251"}; break;
            }
            if(fuels!=null){
                if(pellet){
                    int fIdx = meta/2;
                    int pForm = meta%2;
                    if(fIdx>=0&&fIdx<fuels.length){
                        return fuels[fIdx]+(pForm==1?" Carbide":"")+" Pellet";
                    }
                }else{
                    String[] fuelForms = {" TRISO", " Oxide", " Nitride", " ZA"};
                    int fIdx = meta/4;
                    int fForm = meta%4;
                    if(fIdx>=0&&fIdx<fuels.length&&fForm>=0&&fForm<fuelForms.length){
                        return (depleted?"Depleted ":"")+fuels[fIdx]+fuelForms[fForm];
                    }
                }
            }
            return null;
        }
        String[] forms = {"", " Carbide", " Oxide", " Nitride", " ZA"};
        String[] isotopes = null;
        switch(id){
            case "thorium": isotopes = new String[]{"Thorium-230", "Thorium-232"}; break;
            case "uranium": isotopes = new String[]{"Uranium-233", "Uranium-235", "Uranium-238"}; break;
            case "neptunium": isotopes = new String[]{"Neptunium-236", "Neptunium-237"}; break;
            case "plutonium": isotopes = new String[]{"Plutonium-238", "Plutonium-239", "Plutonium-241", "Plutonium-242"}; break;
            case "americium": isotopes = new String[]{"Americium-241", "Americium-242", "Americium-243"}; break;
            case "curium": isotopes = new String[]{"Curium-243", "Curium-245", "Curium-246", "Curium-247"}; break;
            case "berkelium": isotopes = new String[]{"Berkelium-247", "Berkelium-248"}; break;
            case "californium": isotopes = new String[]{"Californium-249", "Californium-250", "Californium-251", "Californium-252"}; break;
            default: return null;
        }
        int isoIdx = meta/5;
        int formIdx = meta%5;
        if(isoIdx>=0&&isoIdx<isotopes.length&&formIdx>=0&&formIdx<forms.length){
            return isotopes[isoIdx]+forms[formIdx];
        }
        return null;
    }
    static String formatFluidName(NCPFElementDefinition def){
        if(def==null)return "Unknown";
        String raw = def.getName();
        if(raw==null||raw.isEmpty())raw = def.toString();
        int colon = raw.indexOf(':');
        if(colon>=0&&colon<raw.length()-1)raw = raw.substring(colon+1);
        String[] parts = raw.split("_");
        StringBuilder sb = new StringBuilder();
        for(String part : parts){
            if(part.isEmpty())continue;
            if(sb.length()>0)sb.append(' ');
            sb.append(Character.toUpperCase(part.charAt(0)));
            if(part.length()>1)sb.append(part.substring(1));
        }
        return sb.length()>0?sb.toString():raw;
    }
    static String formatNumber(double value){
        if(Math.abs(value-Math.round(value))<0.05)return String.format("%,d", Math.round(value));
        return String.format("%,.1f", value);
    }
    static boolean isFluidDefinition(NCPFElementDefinition def){
        if(def==null)return true;
        if(def instanceof NCPFListElement){
            for(NCPFElementDefinition el : ((NCPFListElement)def).elements){
                if(isFluidDefinition(el))return true;
            }
            return false;
        }
        return "legacy_fluid".equals(def.type)||"fluid".equals(def.type)||"fluid_tag".equals(def.type);
    }
    static String unitFor(NCPFElementDefinition def){
        return isFluidDefinition(def)?"mb/t":"items/t";
    }
    static List<NCPFElementStack> sortedStacks(Iterable<NCPFElementStack> stacks){
        List<NCPFElementStack> list = new ArrayList<>();
        for(NCPFElementStack s : stacks)list.add(s);
        list.sort(Comparator.comparing(s -> s.definition==null?"":String.valueOf(s.definition.getName())));
        return list;
    }
    static void ensureDefaultsRegistered(){
        if(!REGISTRY.isEmpty())return;
        // Overhaul SFR Adapter
        register(OverhaulSFR.class, new MultiblockIOAdapter<OverhaulSFR>(){
            @Override
            public void populatePorts(OverhaulSFR sfr, GraphNode node){
                node.inputPorts.clear();
                node.outputPorts.clear();
                if(!sfr.isCalculated())sfr.recalculate();
                // Fuel inputs & depleted fuel outputs from active fuel cells
                Map<String, NCPFElementDefinition> fuelInDefs = new LinkedHashMap<>();
                Map<String, Double> fuelInRates = new LinkedHashMap<>();
                Map<String, NCPFElementDefinition> fuelOutDefs = new LinkedHashMap<>();
                Map<String, Double> fuelOutRates = new LinkedHashMap<>();
                for(net.ncplanner.plannerator.multiblock.overhaul.fissionsfr.Block b : sfr.getBlocks()){
                    if(b!=null&&b.isFuelCellActive()&&b.fuel!=null&&b.fuel.stats!=null&&b.fuel.stats.time>0&&b.fuel.definition!=null){
                        double time = b.fuel.stats.time;
                        if(b.fuel.definition instanceof NCPFLegacyRecipeElement){
                            NCPFLegacyRecipeElement fDef = (NCPFLegacyRecipeElement)b.fuel.definition;
                            for(NCPFElementStack st : sortedStacks(fDef.inputs)){
                                if(st.definition==null)continue;
                                String key = st.definition.toString();
                                fuelInDefs.putIfAbsent(key, st.definition);
                                fuelInRates.merge(key, st.amount/time, Double::sum);
                            }
                            for(NCPFElementStack st : sortedStacks(fDef.outputs)){
                                if(st.definition==null)continue;
                                String key = st.definition.toString();
                                fuelOutDefs.putIfAbsent(key, st.definition);
                                fuelOutRates.merge(key, st.amount/time, Double::sum);
                            }
                        }else{
                            NCPFElementDefinition inDef = b.fuel.definition;
                            String inKey = inDef.toString();
                            fuelInDefs.putIfAbsent(inKey, inDef);
                            fuelInRates.merge(inKey, 1.0/time, Double::sum);
                            NCPFElementDefinition outDef = deriveDepletedFuel(inDef);
                            if(outDef!=null){
                                String outKey = outDef.toString();
                                fuelOutDefs.putIfAbsent(outKey, outDef);
                                fuelOutRates.merge(outKey, 1.0/time, Double::sum);
                            }
                        }
                    }
                }
                for(Map.Entry<String, NCPFElementDefinition> e : fuelInDefs.entrySet()){
                    NCPFElementDefinition def = e.getValue();
                    double rate = fuelInRates.get(e.getKey());
                    String portId = "fuel_in:"+def.toString();
                    String unit = MachineGraphNode.getUnitFor(def);
                    Image tex = findElementTexture(sfr.getConfiguration(), def, null);
                    String name = findElementDisplayName(sfr.getConfiguration(), def);
                    NodePort port = new NodePort(portId, NodePort.Direction.INPUT, def, name, unit, rate, rate, tex);
                    port.optional = true;
                    node.inputPorts.add(port);
                }
                for(Map.Entry<String, NCPFElementDefinition> e : fuelOutDefs.entrySet()){
                    NCPFElementDefinition def = e.getValue();
                    double rate = fuelOutRates.get(e.getKey());
                    String portId = "fuel_out:"+def.toString();
                    String unit = MachineGraphNode.getUnitFor(def);
                    Image tex = findElementTexture(sfr.getConfiguration(), def, null);
                    String name = findElementDisplayName(sfr.getConfiguration(), def);
                    NodePort port = new NodePort(portId, NodePort.Direction.OUTPUT, def, name, unit, rate, rate, tex);
                    node.outputPorts.add(port);
                }
                if(sfr.coolantRecipe==null||!(sfr.coolantRecipe.definition instanceof NCPFLegacyRecipeElement))return;
                NCPFLegacyRecipeElement recipeDef = (NCPFLegacyRecipeElement)sfr.coolantRecipe.definition;
                float outputRatio = recipeDef.getOutputRatio();
                double outTotal = Math.max(0, sfr.totalOutput);
                double inTotal = outputRatio>0?outTotal/outputRatio:0;
                int totalInAmt = 0;
                for(NCPFElementStack stack : recipeDef.inputs)totalInAmt += stack.amount;
                int totalOutAmt = 0;
                for(NCPFElementStack stack : recipeDef.outputs)totalOutAmt += stack.amount;
                for(NCPFElementStack stack : sortedStacks(recipeDef.inputs)){
                    double rate = totalInAmt>0?inTotal*(stack.amount/(double)totalInAmt):inTotal;
                    String portId = "in:"+stack.definition.getName();
                    Image tex = findElementTexture(sfr.getConfiguration(), stack.definition, sfr.coolantRecipe.getTexture());
                    String name = findElementDisplayName(sfr.getConfiguration(), stack.definition);
                    NodePort port = new NodePort(portId, NodePort.Direction.INPUT, stack.definition,
                            name, "mb/t", rate, rate, tex);
                    port.optional = true;
                    node.inputPorts.add(port);
                }
                for(NCPFElementStack stack : sortedStacks(recipeDef.outputs)){
                    double rate = totalOutAmt>0?outTotal*(stack.amount/(double)totalOutAmt):outTotal;
                    String portId = "out:"+stack.definition.getName();
                    Image tex = findElementTexture(sfr.getConfiguration(), stack.definition, sfr.coolantRecipe.getTexture());
                    String name = findElementDisplayName(sfr.getConfiguration(), stack.definition);
                    NodePort port = new NodePort(portId, NodePort.Direction.OUTPUT, stack.definition,
                            name, "mb/t", rate, rate, tex);
                    node.outputPorts.add(port);
                }
            }
            @Override
            public void evaluate(OverhaulSFR sfr, GraphNode node, Map<String, Double> linkedInputRates){
                if(!sfr.isCalculated())sfr.recalculate();
                double scale = 1.0;
                NodePort.Status worstStatus = NodePort.Status.OK;
                for(NodePort inPort : node.inputPorts){
                    if(linkedInputRates.containsKey(inPort.id)){
                        double supplied = linkedInputRates.get(inPort.id);
                        inPort.actualRate = supplied;
                        double tol = Math.max(1e-9, inPort.rate*1e-3);
                        if(inPort.rate>0&&supplied<inPort.rate-tol){
                            double ratio = Math.max(0, supplied/inPort.rate);
                            scale = Math.min(scale, ratio);
                            inPort.status = supplied<=1e-9?NodePort.Status.BOTTLENECKED:NodePort.Status.UNDERFED;
                            worstStatus = worse(worstStatus, inPort.status);
                        }else{
                            inPort.status = NodePort.Status.OK;
                        }
                    }else{
                        inPort.actualRate = inPort.rate;
                        inPort.status = NodePort.Status.UNLINKED;
                    }
                }
                node.throughputScale = scale;
                double primaryOut = 0;
                for(NodePort outPort : node.outputPorts){
                    outPort.actualRate = outPort.rate*scale;
                    primaryOut = outPort.actualRate;
                }
                if(sfr.netHeat>0){
                    node.diagnostics.add(new NodeDiagnostic(NodeDiagnostic.Severity.WARNING,
                            "Net positive heat (+"+sfr.netHeat+" H/t)"));
                    worstStatus = worse(worstStatus, NodePort.Status.OVERLOADED);
                }
                if(primaryOut<=0.001){
                    node.diagnostics.add(new NodeDiagnostic(NodeDiagnostic.Severity.ERROR,
                            "No coolant output (0 mb/t)"));
                    worstStatus = NodePort.Status.BOTTLENECKED;
                }
                node.overallStatus = worstStatus;
            }
        });
        // Overhaul MSR Adapter
        register(OverhaulMSR.class, new MultiblockIOAdapter<OverhaulMSR>(){
            @Override
            public void populatePorts(OverhaulMSR msr, GraphNode node){
                node.inputPorts.clear();
                node.outputPorts.clear();
                if(!msr.isCalculated())msr.recalculate();
                Map<String, NCPFElementDefinition> inDefs = new LinkedHashMap<>();
                Map<String, Double> inRates = new LinkedHashMap<>();
                Map<String, NCPFElementDefinition> outDefs = new LinkedHashMap<>();
                Map<String, Double> outRates = new LinkedHashMap<>();
                for(net.ncplanner.plannerator.multiblock.overhaul.fissionmsr.Block b : msr.getBlocks()){
                    if(b!=null&&b.isFuelVesselActive()&&b.fuel!=null&&b.fuel.stats!=null&&b.fuel.stats.time>0&&b.fuel.definition!=null){
                        double time = b.fuel.stats.time;
                        if(b.fuel.definition instanceof NCPFLegacyRecipeElement){
                            NCPFLegacyRecipeElement fDef = (NCPFLegacyRecipeElement)b.fuel.definition;
                            for(NCPFElementStack st : sortedStacks(fDef.inputs)){
                                if(st.definition==null)continue;
                                String key = st.definition.toString();
                                inDefs.putIfAbsent(key, st.definition);
                                inRates.merge(key, st.amount/time, Double::sum);
                            }
                            for(NCPFElementStack st : sortedStacks(fDef.outputs)){
                                if(st.definition==null)continue;
                                String key = st.definition.toString();
                                outDefs.putIfAbsent(key, st.definition);
                                outRates.merge(key, st.amount/time, Double::sum);
                            }
                        }else{
                            NCPFElementDefinition inDef = b.fuel.definition;
                            String inKey = inDef.toString();
                            inDefs.putIfAbsent(inKey, inDef);
                            inRates.merge(inKey, 1.0/time, Double::sum);
                            NCPFElementDefinition outDef = deriveDepletedFuel(inDef);
                            if(outDef!=null){
                                String outKey = outDef.toString();
                                outDefs.putIfAbsent(outKey, outDef);
                                outRates.merge(outKey, 1.0/time, Double::sum);
                            }
                        }
                    }
                    if(b!=null&&b.isHeaterActive()&&b.heaterRecipe!=null&&b.cluster!=null
                            &&b.heaterRecipe.definition instanceof NCPFLegacyRecipeElement){
                        NCPFLegacyRecipeElement hDef = (NCPFLegacyRecipeElement)b.heaterRecipe.definition;
                        double mult = b.cluster.efficiency*msr.sparsityMult;
                        for(NCPFElementStack st : sortedStacks(hDef.inputs)){
                            if(st.definition==null)continue;
                            String key = st.definition.toString();
                            inDefs.putIfAbsent(key, st.definition);
                            inRates.merge(key, st.amount*mult, Double::sum);
                        }
                        for(NCPFElementStack st : sortedStacks(hDef.outputs)){
                            if(st.definition==null)continue;
                            String key = st.definition.toString();
                            outDefs.putIfAbsent(key, st.definition);
                            outRates.merge(key, st.amount*mult, Double::sum);
                        }
                    }
                }
                for(Map.Entry<String, NCPFElementDefinition> e : inDefs.entrySet()){
                    NCPFElementDefinition def = e.getValue();
                    double rate = inRates.get(e.getKey());
                    String unit = MachineGraphNode.getUnitFor(def);
                    Image tex = findElementTexture(msr.getConfiguration(), def, null);
                    String name = findElementDisplayName(msr.getConfiguration(), def);
                    NodePort port = new NodePort("in:"+def.toString(), NodePort.Direction.INPUT, def, name, unit, rate, rate, tex);
                    port.optional = true;
                    node.inputPorts.add(port);
                }
                for(Map.Entry<String, NCPFElementDefinition> e : outDefs.entrySet()){
                    NCPFElementDefinition def = e.getValue();
                    double rate = outRates.get(e.getKey());
                    String unit = MachineGraphNode.getUnitFor(def);
                    Image tex = findElementTexture(msr.getConfiguration(), def, null);
                    String name = findElementDisplayName(msr.getConfiguration(), def);
                    NodePort port = new NodePort("out:"+def.toString(), NodePort.Direction.OUTPUT, def, name, unit, rate, rate, tex);
                    node.outputPorts.add(port);
                }
            }
            @Override
            public void evaluate(OverhaulMSR msr, GraphNode node, Map<String, Double> linkedInputRates){
                if(!msr.isCalculated())msr.recalculate();
                double scale = 1.0;
                NodePort.Status worstStatus = NodePort.Status.OK;
                for(NodePort inPort : node.inputPorts){
                    if(linkedInputRates.containsKey(inPort.id)){
                        double supplied = linkedInputRates.get(inPort.id);
                        inPort.actualRate = supplied;
                        double tol = Math.max(1e-9, inPort.rate*1e-3);
                        if(inPort.rate>0&&supplied<inPort.rate-tol){
                            double ratio = Math.max(0, supplied/inPort.rate);
                            scale = Math.min(scale, ratio);
                            inPort.status = supplied<=1e-9?NodePort.Status.BOTTLENECKED:NodePort.Status.UNDERFED;
                            worstStatus = worse(worstStatus, inPort.status);
                        }else{
                            inPort.status = NodePort.Status.OK;
                        }
                    }else{
                        inPort.actualRate = inPort.rate;
                        inPort.status = NodePort.Status.UNLINKED;
                    }
                }
                node.throughputScale = scale;
                for(NodePort outPort : node.outputPorts){
                    outPort.actualRate = outPort.rate*scale;
                }
                if(msr.netHeat>0){
                    node.diagnostics.add(new NodeDiagnostic(NodeDiagnostic.Severity.WARNING,
                            "Net positive heat (+"+msr.netHeat+" H/t)"));
                    worstStatus = worse(worstStatus, NodePort.Status.OVERLOADED);
                }
                node.overallStatus = worstStatus;
            }
        });
        // Overhaul Turbine Adapter
        register(OverhaulTurbine.class, new MultiblockIOAdapter<OverhaulTurbine>(){
            @Override
            public void populatePorts(OverhaulTurbine turbine, GraphNode node){
                node.inputPorts.clear();
                node.outputPorts.clear();
                if(!turbine.isCalculated())turbine.recalculate();
                if(turbine.recipe==null||!(turbine.recipe.definition instanceof NCPFLegacyRecipeElement))return;
                NCPFLegacyRecipeElement recipeDef = (NCPFLegacyRecipeElement)turbine.recipe.definition;
                float outputRatio = recipeDef.getOutputRatio();
                double maxIn = Math.max(0, turbine.maxInput);
                double maxUnsafe = Math.max(maxIn, turbine.maxUnsafeInput);
                double nominalOut = turbine.getInputRate()*outputRatio;
                int totalInAmt = 0;
                for(NCPFElementStack stack : recipeDef.inputs)totalInAmt += stack.amount;
                int totalOutAmt = 0;
                for(NCPFElementStack stack : recipeDef.outputs)totalOutAmt += stack.amount;
                for(NCPFElementStack stack : sortedStacks(recipeDef.inputs)){
                    double share = totalInAmt>0?(stack.amount/(double)totalInAmt):1.0;
                    String portId = "in:"+stack.definition.getName();
                    Image tex = findElementTexture(turbine.getConfiguration(), stack.definition, turbine.recipe.getTexture());
                    String name = findElementDisplayName(turbine.getConfiguration(), stack.definition);
                    NodePort port = new NodePort(portId, NodePort.Direction.INPUT, stack.definition,
                            name, "mb/t", maxIn*share, maxUnsafe*share, tex);
                    port.optional = true;
                    node.inputPorts.add(port);
                }
                for(NCPFElementStack stack : sortedStacks(recipeDef.outputs)){
                    double share = totalOutAmt>0?(stack.amount/(double)totalOutAmt):1.0;
                    String portId = "out:"+stack.definition.getName();
                    Image tex = findElementTexture(turbine.getConfiguration(), stack.definition, null);
                    String name = findElementDisplayName(turbine.getConfiguration(), stack.definition);
                    NodePort port = new NodePort(portId, NodePort.Direction.OUTPUT, stack.definition,
                            name, "mb/t", nominalOut*share, nominalOut*share, tex);
                    node.outputPorts.add(port);
                }
                // Connectable RF output port
                NodePort rfPort = new NodePort("out:rf", NodePort.Direction.OUTPUT, NodePort.RF_RESOURCE,
                        "RF", "RF/t", Math.max(0, turbine.getTotalOutput()), Math.max(0, turbine.getTotalOutput()), null);
                rfPort.connectable = true;
                rfPort.color = new Color(210, 50, 45, 255);
                node.outputPorts.add(rfPort);
            }
            @Override
            public void evaluate(OverhaulTurbine turbine, GraphNode node, Map<String, Double> linkedInputRates){
                NodePort primaryIn = node.inputPorts.isEmpty()?null:node.inputPorts.get(0);
                boolean linked = primaryIn!=null&&linkedInputRates.containsKey(primaryIn.id);
                double supplied = linked?linkedInputRates.get(primaryIn.id):-1;
                turbine.linkedInputRate = linked?supplied:-1;
                turbine.recalculate();
                if(primaryIn!=null){
                    primaryIn.rate = turbine.maxInput;
                    primaryIn.maxRate = Math.max(turbine.maxInput, turbine.maxUnsafeInput);
                    primaryIn.actualRate = linked?supplied:turbine.maxInput;
                }
                float outputRatio = (turbine.recipe!=null&&turbine.recipe.definition instanceof NCPFLegacyRecipeElement)
                        ?((NCPFLegacyRecipeElement)turbine.recipe.definition).getOutputRatio():1f;
                double actualProcessed = turbine.rotorValid?turbine.getInputRate():0;
                for(NodePort outPort : node.outputPorts){
                    if("out:rf".equals(outPort.id)){
                        long outRF = turbine.rotorValid?turbine.getTotalOutput():0;
                        outPort.rate = outRF;
                        outPort.maxRate = outRF;
                        outPort.actualRate = outRF;
                        outPort.usedRate = 0;
                        outPort.status = turbine.rotorValid?NodePort.Status.OK:NodePort.Status.BOTTLENECKED;
                        outPort.tooltipExtra = null;
                    }else{
                        outPort.rate = turbine.maxInput*outputRatio;
                        outPort.maxRate = turbine.maxUnsafeInput*outputRatio;
                        outPort.actualRate = actualProcessed*outputRatio;
                    }
                }
                node.powerOutputRF = turbine.rotorValid?turbine.getTotalOutput():0;
                if(!turbine.rotorValid){
                    node.overallStatus = NodePort.Status.BOTTLENECKED;
                    if(primaryIn!=null)primaryIn.status = NodePort.Status.BOTTLENECKED;
                    node.diagnostics.add(new NodeDiagnostic(NodeDiagnostic.Severity.ERROR, "Invalid turbine rotor"));
                    return;
                }
                if(!linked){
                    node.overallStatus = NodePort.Status.UNLINKED;
                    if(primaryIn!=null)primaryIn.status = NodePort.Status.UNLINKED;
                    node.throughputScale = 1.0;
                }else{
                    node.throughputScale = turbine.maxInput>0?Math.min(1.0, supplied/turbine.maxInput):0;
                    if(supplied<=0.001){
                        primaryIn.status = NodePort.Status.BOTTLENECKED;
                        node.overallStatus = NodePort.Status.BOTTLENECKED;
                        node.diagnostics.add(new NodeDiagnostic(NodeDiagnostic.Severity.ERROR,
                                "No input flow (0 / "+formatNumber(turbine.maxInput)+" mb/t)", primaryIn.id));
                    }else if(supplied>turbine.maxUnsafeInput+0.05){
                        primaryIn.status = NodePort.Status.BOTTLENECKED;
                        node.overallStatus = NodePort.Status.BOTTLENECKED;
                        double excess = supplied-turbine.maxUnsafeInput;
                        node.diagnostics.add(new NodeDiagnostic(NodeDiagnostic.Severity.ERROR,
                                "OVER-UTILIZED! Turbine will explode (+"+formatNumber(excess)+" excess)", primaryIn.id));
                    }else if(supplied>turbine.maxInput+0.05){
                        primaryIn.status = NodePort.Status.OVERLOADED;
                        node.overallStatus = NodePort.Status.OVERLOADED;
                        node.diagnostics.add(new NodeDiagnostic(NodeDiagnostic.Severity.ERROR,
                                "OVER-UTILIZED! Turbine will explode ("+formatNumber(supplied)+"/"+formatNumber(turbine.maxInput)+" mb/t)", primaryIn.id));
                    }else{
                        primaryIn.status = NodePort.Status.OK;
                        node.overallStatus = NodePort.Status.OK;
                    }
                }
            }
        });
        // Overhaul Electrolyzer Adapter (respects multiblock electrolyteFillLevel; reservoir is not consumed per tick)
        register(OverhaulElectrolyzer.class, new MultiblockIOAdapter<OverhaulElectrolyzer>(){
            @Override
            public void populatePorts(OverhaulElectrolyzer elec, GraphNode node){
                node.inputPorts.clear();
                node.outputPorts.clear();
                if(!elec.isCalculated())elec.recalculate();
                if(elec.recipe==null||!(elec.recipe.definition instanceof NCPFLegacyRecipeElement))return;
                NCPFLegacyRecipeElement recipeDef = (NCPFLegacyRecipeElement)elec.recipe.definition;
                double batchesPerTick = (elec.structureValid&&elec.processTime>0)?(1.0/elec.processTime):0.0;
                for(NCPFElementStack stack : sortedStacks(recipeDef.inputs)){
                    if(stack.amount<=0)continue;
                    double rate = batchesPerTick*stack.amount;
                    String portId = "in:"+stack.definition.getName();
                    Image tex = findElementTexture(elec.getConfiguration(), stack.definition, null);
                    String name = findElementDisplayName(elec.getConfiguration(), stack.definition);
                    NodePort port = new NodePort(portId, NodePort.Direction.INPUT, stack.definition,
                            name, unitFor(stack.definition), rate, rate, tex);
                    port.optional = true;
                    node.inputPorts.add(port);
                }
                for(NCPFElementStack stack : sortedStacks(recipeDef.outputs)){
                    if(stack.amount<=0)continue;
                    double rate = batchesPerTick*stack.amount;
                    String portId = "out:"+stack.definition.getName();
                    Image tex = findElementTexture(elec.getConfiguration(), stack.definition, null);
                    String name = findElementDisplayName(elec.getConfiguration(), stack.definition);
                    NodePort port = new NodePort(portId, NodePort.Direction.OUTPUT, stack.definition,
                            name, unitFor(stack.definition), rate, rate, tex);
                    node.outputPorts.add(port);
                }
                // Connectable RF consumption input
                NodePort rfIn = new NodePort("in:rf", NodePort.Direction.INPUT, NodePort.RF_RESOURCE,
                        "Power Draw", "RF/t", Math.max(0, elec.processPower), Double.MAX_VALUE, null);
                rfIn.connectable = true;
                rfIn.optional = true;
                rfIn.color = new Color(210, 120, 45, 255);
                node.inputPorts.add(rfIn);
            }
            @Override
            public void evaluate(OverhaulElectrolyzer elec, GraphNode node, Map<String, Double> linkedInputRates){
                if(!elec.isCalculated())elec.recalculate();
                if(!elec.structureValid||elec.recipe==null||!(elec.recipe.definition instanceof NCPFLegacyRecipeElement)){
                    node.overallStatus = NodePort.Status.BOTTLENECKED;
                    node.diagnostics.add(new NodeDiagnostic(NodeDiagnostic.Severity.ERROR,
                            elec.errors.isEmpty()?"Invalid electrolyzer":elec.errors.get(0)));
                    for(NodePort outPort : node.outputPorts)outPort.actualRate = 0;
                    return;
                }
                double fillLevel = Math.max(0.0, Math.min(1.0, elec.electrolyteFillLevel));
                NodePort.Status worstStatus = NodePort.Status.OK;
                if(fillLevel<=0.001){
                    worstStatus = NodePort.Status.BOTTLENECKED;
                    node.diagnostics.add(new NodeDiagnostic(NodeDiagnostic.Severity.ERROR,
                            "Electrolyte reservoir empty (0% fill)"));
                }
                // Evaluate process input ports (capped intake)
                double processScale = fillLevel>0.001?1.0:0.0;
                for(NodePort inPort : node.inputPorts){
                    if(!inPort.connectable||"in:rf".equals(inPort.id))continue;
                    if(linkedInputRates.containsKey(inPort.id)){
                        double supplied = linkedInputRates.get(inPort.id);
                        inPort.actualRate = supplied;
                        double tol = Math.max(1e-9, inPort.rate*1e-3);
                        if(inPort.rate<=0){
                            inPort.status = supplied>1e-6?NodePort.Status.BOTTLENECKED:NodePort.Status.OK;
                        }else if(supplied<inPort.rate-tol){
                            processScale = Math.min(processScale, Math.max(0.0, supplied/inPort.rate));
                            inPort.status = supplied<=1e-9?NodePort.Status.BOTTLENECKED:NodePort.Status.UNDERFED;
                            worstStatus = worse(worstStatus, inPort.status);
                        }else if(supplied>inPort.maxRate+tol){
                            inPort.status = NodePort.Status.BOTTLENECKED;
                            worstStatus = worse(worstStatus, NodePort.Status.BOTTLENECKED);
                        }else{
                            inPort.status = NodePort.Status.OK;
                        }
                    }else{
                        inPort.actualRate = inPort.rate;
                        inPort.status = NodePort.Status.UNLINKED;
                    }
                }
                double nominalPower = Math.max(0, elec.processPower);
                double materialScale = processScale;
                NodePort rfIn = node.getInputPort("in:rf");
                if(rfIn!=null){
                    double neededPower = nominalPower*materialScale;
                    rfIn.rate = neededPower;
                    rfIn.maxRate = Double.MAX_VALUE;
                    if(linkedInputRates.containsKey(rfIn.id)){
                        double suppliedRF = linkedInputRates.get(rfIn.id);
                        double rfTol = Math.max(1e-6, neededPower*1e-3);
                        if(neededPower>1e-9&&suppliedRF<neededPower-rfTol){
                            double powerScale = nominalPower>0?Math.max(0.0, suppliedRF/nominalPower):0.0;
                            processScale = Math.min(processScale, powerScale);
                            rfIn.actualRate = Math.max(0.0, suppliedRF);
                            rfIn.status = suppliedRF<=1e-6?NodePort.Status.BOTTLENECKED:NodePort.Status.UNDERFED;
                            worstStatus = worse(worstStatus, rfIn.status);
                        }else{
                            rfIn.actualRate = neededPower;
                            rfIn.status = NodePort.Status.OK;
                        }
                    }else{
                        rfIn.actualRate = neededPower;
                        rfIn.status = NodePort.Status.UNLINKED;
                    }
                }
                node.throughputScale = fillLevel*processScale;
                for(NodePort outPort : node.outputPorts){
                    outPort.actualRate = outPort.rate*processScale;
                }
                node.powerOutputRF = -nominalPower*processScale;
                node.overallStatus = worstStatus;
            }
        });
        // Overhaul Condenser Adapter (respects multiblock shellFillLevel; shell fluid is not consumed per tick)
        register(OverhaulCondenser.class, new MultiblockIOAdapter<OverhaulCondenser>(){
            @Override
            public void populatePorts(OverhaulCondenser condenser, GraphNode node){
                node.inputPorts.clear();
                node.outputPorts.clear();
                if(!condenser.isCalculated())condenser.recalculate();
                for(int i = 0; i<condenser.networks.size(); i++){
                    OverhaulCondenser.TubeNetwork net = condenser.networks.get(i);
                    if(!net.valid||net.recipe==null||!(net.recipe.definition instanceof NCPFLegacyRecipeElement))continue;
                    NCPFLegacyRecipeElement recipeDef = (NCPFLegacyRecipeElement)net.recipe.definition;
                    List<NCPFElementStack> ins = sortedStacks(recipeDef.inputs);
                    List<NCPFElementStack> outs = sortedStacks(recipeDef.outputs);
                    if(!ins.isEmpty()){
                        NCPFElementStack st = ins.get(0);
                        Image tex = findElementTexture(condenser.getConfiguration(), st.definition, net.recipe.getTexture());
                        String name = findElementDisplayName(condenser.getConfiguration(), st.definition);
                        NodePort port = new NodePort("in:net"+i+":"+st.definition.getName(), NodePort.Direction.INPUT,
                                st.definition, name, "mb/t", Math.max(0, net.inputRate), Math.max(0, net.inputRate), tex);
                        port.optional = true;
                        node.inputPorts.add(port);
                    }
                    if(!outs.isEmpty()){
                        NCPFElementStack st = outs.get(0);
                        Image tex = findElementTexture(condenser.getConfiguration(), st.definition, null);
                        String name = findElementDisplayName(condenser.getConfiguration(), st.definition);
                        NodePort port = new NodePort("out:net"+i+":"+st.definition.getName(), NodePort.Direction.OUTPUT,
                                st.definition, name, "mb/t", Math.max(0, net.outputRate), Math.max(0, net.outputRate), tex);
                        node.outputPorts.add(port);
                    }
                }
            }
            @Override
            public void evaluate(OverhaulCondenser condenser, GraphNode node, Map<String, Double> linkedInputRates){
                if(!condenser.isCalculated())condenser.recalculate();
                if(!condenser.structureValid){
                    node.overallStatus = NodePort.Status.BOTTLENECKED;
                    node.diagnostics.add(new NodeDiagnostic(NodeDiagnostic.Severity.ERROR,
                            condenser.errors.isEmpty()?"Invalid condenser":condenser.errors.get(0)));
                    for(NodePort outPort : node.outputPorts)outPort.actualRate = 0;
                    return;
                }
                double shellFill = Math.max(0.0, Math.min(1.0, condenser.shellFillLevel));
                NodePort.Status worstStatus = NodePort.Status.OK;
                if(shellFill<=0.001){
                    worstStatus = NodePort.Status.BOTTLENECKED;
                    node.diagnostics.add(new NodeDiagnostic(NodeDiagnostic.Severity.ERROR,
                            "Dissipation fluid shell empty (0% fill)"));
                }
                for(int i = 0; i<condenser.networks.size(); i++){
                    OverhaulCondenser.TubeNetwork net = condenser.networks.get(i);
                    if(!net.valid||net.recipe==null||!(net.recipe.definition instanceof NCPFLegacyRecipeElement))continue;
                    NCPFLegacyRecipeElement recipeDef = (NCPFLegacyRecipeElement)net.recipe.definition;
                    List<NCPFElementStack> ins = sortedStacks(recipeDef.inputs);
                    List<NCPFElementStack> outs = sortedStacks(recipeDef.outputs);
                    NodePort inPort = ins.isEmpty()?null:node.getInputPort("in:net"+i+":"+ins.get(0).definition.getName());
                    NodePort outPort = outs.isEmpty()?null:node.getOutputPort("out:net"+i+":"+outs.get(0).definition.getName());
                    double maxIn = Math.max(0, net.inputRate);
                    double maxOut = Math.max(0, net.outputRate);
                    double netScale = 1.0;
                    if(inPort!=null){
                        inPort.rate = maxIn;
                        inPort.maxRate = maxIn;
                        if(linkedInputRates.containsKey(inPort.id)){
                            double supplied = linkedInputRates.get(inPort.id);
                            inPort.actualRate = supplied;
                            if(maxIn<=0){
                                netScale = 0.0;
                                inPort.status = supplied>0.05?NodePort.Status.BOTTLENECKED:NodePort.Status.OK;
                                if(supplied>0.05)worstStatus = worse(worstStatus, NodePort.Status.BOTTLENECKED);
                            }else if(supplied>maxIn+0.05){
                                netScale = 1.0;
                                inPort.status = NodePort.Status.BOTTLENECKED;
                                worstStatus = worse(worstStatus, NodePort.Status.BOTTLENECKED);
                            }else if(supplied<maxIn-0.05){
                                netScale = Math.max(0.0, supplied/maxIn);
                                inPort.status = supplied<=0.001?NodePort.Status.BOTTLENECKED:NodePort.Status.OK;
                                if(supplied<=0.001)worstStatus = worse(worstStatus, NodePort.Status.BOTTLENECKED);
                            }else{
                                inPort.status = NodePort.Status.OK;
                            }
                        }else{
                            inPort.actualRate = maxIn;
                            inPort.status = NodePort.Status.UNLINKED;
                        }
                    }
                    if(outPort!=null){
                        outPort.rate = maxOut;
                        outPort.maxRate = maxOut;
                        outPort.actualRate = maxOut*netScale;
                    }
                }
                node.throughputScale = shellFill;
                node.overallStatus = worstStatus;
            }
        });
        // Overhaul PBR Adapter (active cooler coolant inputs & heated coolant outputs)
        register(OverhaulPBR.class, new MultiblockIOAdapter<OverhaulPBR>(){
            @Override
            public void populatePorts(OverhaulPBR pbr, GraphNode node){
                node.inputPorts.clear();
                node.outputPorts.clear();
                if(!pbr.isCalculated())pbr.recalculate();
                float heatPerMb = pbr.getSpecificConfiguration()!=null&&pbr.getSpecificConfiguration().settings!=null
                        ?pbr.getSpecificConfiguration().settings.coolerCoolantHeatPerMb:32f;
                if(heatPerMb<=0)heatPerMb = 32f;
                Map<String, NCPFElementDefinition> inDefs = new LinkedHashMap<>();
                Map<String, Double> inRates = new LinkedHashMap<>();
                Map<String, NCPFElementDefinition> outDefs = new LinkedHashMap<>();
                Map<String, Double> outRates = new LinkedHashMap<>();
                synchronized(pbr.clusters){
                    for(OverhaulPBR.Cluster c : pbr.clusters){
                        float heatRatio = (c.totalCooling==0||c.totalHeat>=c.totalCooling)?1f:(c.totalHeat/(float)c.totalCooling);
                        float heatingSpeed = c.efficiency*pbr.sparsityMult*heatRatio;
                        for(net.ncplanner.plannerator.multiblock.overhaul.fissionpbr.Block b : c.blocks){
                            if(!b.isCoolerActive()||b.coolerRecipe==null)continue;
                            NCPFLegacyRecipeElement rdef = b.coolerRecipe.getRecipeDefinition();
                            int inputAmt = 1;
                            if(!rdef.inputs.isEmpty()){
                                inputAmt = Math.max(1, rdef.inputs.iterator().next().amount);
                            }
                            double speed = heatingSpeed*b.coolerRecipe.stats.cooling/(heatPerMb*inputAmt);
                            for(NCPFElementStack st : sortedStacks(rdef.inputs)){
                                if(st.amount<=0)continue;
                                String key = st.definition.getName();
                                inDefs.putIfAbsent(key, st.definition);
                                inRates.merge(key, speed*st.amount, Double::sum);
                            }
                            for(NCPFElementStack st : sortedStacks(rdef.outputs)){
                                if(st.amount<=0)continue;
                                String key = st.definition.getName();
                                outDefs.putIfAbsent(key, st.definition);
                                outRates.merge(key, speed*st.amount, Double::sum);
                            }
                        }
                    }
                }
                // PBR TRISO fuel inputs & depleted TRISO fuel outputs from active fuel chambers
                Map<String, NCPFElementDefinition> fuelInDefs = new LinkedHashMap<>();
                Map<String, Double> fuelInRates = new LinkedHashMap<>();
                Map<String, NCPFElementDefinition> fuelOutDefs = new LinkedHashMap<>();
                Map<String, Double> fuelOutRates = new LinkedHashMap<>();
                for(net.ncplanner.plannerator.multiblock.overhaul.fissionpbr.Block b : pbr.getBlocks()){
                    if(b!=null&&b.isFuelChamberActive()&&b.fuel!=null&&b.fuel.stats!=null&&b.fuel.stats.time>0&&b.fuel.definition!=null){
                        double time = b.fuel.stats.time;
                        if(b.fuel.definition instanceof NCPFLegacyRecipeElement){
                            NCPFLegacyRecipeElement fDef = (NCPFLegacyRecipeElement)b.fuel.definition;
                            for(NCPFElementStack st : sortedStacks(fDef.inputs)){
                                if(st.definition==null)continue;
                                String key = st.definition.toString();
                                fuelInDefs.putIfAbsent(key, st.definition);
                                fuelInRates.merge(key, st.amount/time, Double::sum);
                            }
                            for(NCPFElementStack st : sortedStacks(fDef.outputs)){
                                if(st.definition==null)continue;
                                String key = st.definition.toString();
                                fuelOutDefs.putIfAbsent(key, st.definition);
                                fuelOutRates.merge(key, st.amount/time, Double::sum);
                            }
                        }else{
                            NCPFElementDefinition inDef = b.fuel.definition;
                            String inKey = inDef.toString();
                            fuelInDefs.putIfAbsent(inKey, inDef);
                            fuelInRates.merge(inKey, 1.0/time, Double::sum);
                            NCPFElementDefinition outDef = deriveDepletedFuel(inDef);
                            if(outDef!=null){
                                String outKey = outDef.toString();
                                fuelOutDefs.putIfAbsent(outKey, outDef);
                                fuelOutRates.merge(outKey, 1.0/time, Double::sum);
                            }
                        }
                    }
                }
                for(Map.Entry<String, NCPFElementDefinition> e : fuelInDefs.entrySet()){
                    NCPFElementDefinition def = e.getValue();
                    double rate = fuelInRates.get(e.getKey());
                    String unit = MachineGraphNode.getUnitFor(def);
                    Image tex = findElementTexture(pbr.getConfiguration(), def, null);
                    String name = findElementDisplayName(pbr.getConfiguration(), def);
                    NodePort port = new NodePort("fuel_in:"+def.toString(), NodePort.Direction.INPUT, def, name, unit, rate, rate, tex);
                    port.optional = true;
                    node.inputPorts.add(port);
                }
                for(Map.Entry<String, NCPFElementDefinition> e : fuelOutDefs.entrySet()){
                    NCPFElementDefinition def = e.getValue();
                    double rate = fuelOutRates.get(e.getKey());
                    String unit = MachineGraphNode.getUnitFor(def);
                    Image tex = findElementTexture(pbr.getConfiguration(), def, null);
                    String name = findElementDisplayName(pbr.getConfiguration(), def);
                    NodePort port = new NodePort("fuel_out:"+def.toString(), NodePort.Direction.OUTPUT, def, name, unit, rate, rate, tex);
                    node.outputPorts.add(port);
                }
                List<String> inKeys = new ArrayList<>(inDefs.keySet());
                inKeys.sort(String::compareTo);
                for(String key : inKeys){
                    NCPFElementDefinition def = inDefs.get(key);
                    double rate = inRates.getOrDefault(key, 0.0);
                    Image tex = findElementTexture(pbr.getConfiguration(), def, null);
                    String name = findElementDisplayName(pbr.getConfiguration(), def);
                    NodePort port = new NodePort("in:"+key, NodePort.Direction.INPUT, def, name, "mb/t", rate, rate, tex);
                    port.optional = true;
                    node.inputPorts.add(port);
                }
                List<String> outKeys = new ArrayList<>(outDefs.keySet());
                outKeys.sort(String::compareTo);
                for(String key : outKeys){
                    NCPFElementDefinition def = outDefs.get(key);
                    double rate = outRates.getOrDefault(key, 0.0);
                    Image tex = findElementTexture(pbr.getConfiguration(), def, null);
                    String name = findElementDisplayName(pbr.getConfiguration(), def);
                    NodePort port = new NodePort("out:"+key, NodePort.Direction.OUTPUT, def, name, "mb/t", rate, rate, tex);
                    node.outputPorts.add(port);
                }
            }
            @Override
            public void evaluate(OverhaulPBR pbr, GraphNode node, Map<String, Double> linkedInputRates){
                if(!pbr.isCalculated())pbr.recalculate();
                double scale = 1.0;
                NodePort.Status worstStatus = NodePort.Status.OK;
                for(NodePort inPort : node.inputPorts){
                    if(linkedInputRates.containsKey(inPort.id)){
                        double supplied = linkedInputRates.get(inPort.id);
                        inPort.actualRate = supplied;
                        double tol = Math.max(1e-9, inPort.rate*1e-3);
                        if(inPort.rate>0&&supplied<inPort.rate-tol){
                            scale = Math.min(scale, Math.max(0.0, supplied/inPort.rate));
                            inPort.status = supplied<=1e-9?NodePort.Status.BOTTLENECKED:NodePort.Status.UNDERFED;
                            worstStatus = worse(worstStatus, inPort.status);
                        }else{
                            inPort.status = NodePort.Status.OK;
                        }
                    }else{
                        inPort.actualRate = inPort.rate;
                        inPort.status = NodePort.Status.UNLINKED;
                    }
                }
                node.throughputScale = scale;
                double totalOut = 0;
                for(NodePort outPort : node.outputPorts){
                    outPort.actualRate = outPort.rate*scale;
                    totalOut += outPort.actualRate;
                }
                if(pbr.netHeat>0){
                    node.diagnostics.add(new NodeDiagnostic(NodeDiagnostic.Severity.WARNING,
                            "Net positive heat (+"+pbr.netHeat+" H/t)"));
                    worstStatus = worse(worstStatus, NodePort.Status.OVERLOADED);
                }
                if(totalOut<=0.001&&!node.outputPorts.isEmpty()){
                    node.diagnostics.add(new NodeDiagnostic(NodeDiagnostic.Severity.ERROR,
                            "No coolant output (0 mb/t)"));
                    worstStatus = NodePort.Status.BOTTLENECKED;
                }
                node.overallStatus = worstStatus;
            }
        });
        // Overhaul Heat Exchanger Adapter
        register(OverhaulHeatExchanger.class, new MultiblockIOAdapter<OverhaulHeatExchanger>(){
            @Override
            public void populatePorts(OverhaulHeatExchanger hx, GraphNode node){
                node.inputPorts.clear();
                node.outputPorts.clear();
                if(!hx.isCalculated())hx.recalculate();
                // Shell fluid input & output
                if(hx.shellRecipe!=null&&hx.shellRecipe.definition instanceof NCPFLegacyRecipeElement){
                    NCPFLegacyRecipeElement shellDef = (NCPFLegacyRecipeElement)hx.shellRecipe.definition;
                    List<NCPFElementStack> sIn = sortedStacks(shellDef.inputs);
                    List<NCPFElementStack> sOut = sortedStacks(shellDef.outputs);
                    if(!sIn.isEmpty()){
                        NCPFElementStack st = sIn.get(0);
                        Image tex = findElementTexture(hx.getConfiguration(), st.definition, hx.shellRecipe.getTexture());
                        String name = findElementDisplayName(hx.getConfiguration(), st.definition);
                        NodePort port = new NodePort("in:shell:"+st.definition.getName(), NodePort.Direction.INPUT,
                                st.definition, name, "mb/t", Math.max(0, hx.totalShellInputRate), Math.max(0, hx.totalShellInputRate), tex);
                        port.optional = true;
                        node.inputPorts.add(port);
                    }
                    if(!sOut.isEmpty()){
                        NCPFElementStack st = sOut.get(0);
                        Image tex = findElementTexture(hx.getConfiguration(), st.definition, null);
                        String name = findElementDisplayName(hx.getConfiguration(), st.definition);
                        NodePort port = new NodePort("out:shell:"+st.definition.getName(), NodePort.Direction.OUTPUT,
                                st.definition, name, "mb/t", Math.max(0, hx.totalShellOutputRate), Math.max(0, hx.totalShellOutputRate), tex);
                        node.outputPorts.add(port);
                    }
                }
                // Tube networks
                for(int i = 0; i<hx.networks.size(); i++){
                    TubeNetwork net = hx.networks.get(i);
                    if(!net.active||net.recipe==null||!(net.recipe.definition instanceof NCPFLegacyRecipeElement))continue;
                    NCPFLegacyRecipeElement netDef = (NCPFLegacyRecipeElement)net.recipe.definition;
                    List<NCPFElementStack> ins = sortedStacks(netDef.inputs);
                    List<NCPFElementStack> outs = sortedStacks(netDef.outputs);
                    if(!ins.isEmpty()){
                        NCPFElementStack st = ins.get(0);
                        Image tex = findElementTexture(hx.getConfiguration(), st.definition, net.recipe.getTexture());
                        String name = findElementDisplayName(hx.getConfiguration(), st.definition);
                        NodePort port = new NodePort("in:net"+i+":"+st.definition.getName(), NodePort.Direction.INPUT,
                                st.definition, name, "mb/t", Math.max(0, net.tubeInputRate), Math.max(0, net.tubeInputRate), tex);
                        port.optional = true;
                        node.inputPorts.add(port);
                    }
                    if(!outs.isEmpty()){
                        NCPFElementStack st = outs.get(0);
                        Image tex = findElementTexture(hx.getConfiguration(), st.definition, null);
                        String name = findElementDisplayName(hx.getConfiguration(), st.definition);
                        NodePort port = new NodePort("out:net"+i+":"+st.definition.getName(), NodePort.Direction.OUTPUT,
                                st.definition, name, "mb/t", Math.max(0, net.tubeOutputRate), Math.max(0, net.tubeOutputRate), tex);
                        node.outputPorts.add(port);
                    }
                }
            }
            @Override
            public void evaluate(OverhaulHeatExchanger hx, GraphNode node, Map<String, Double> linkedInputRates){
                if(!hx.isCalculated())hx.recalculate();
                if(!hx.structureValid){
                    node.overallStatus = NodePort.Status.BOTTLENECKED;
                    node.diagnostics.add(new NodeDiagnostic(NodeDiagnostic.Severity.ERROR,
                            hx.errors.isEmpty()?"Invalid heat exchanger":hx.errors.get(0)));
                    for(NodePort outPort : node.outputPorts)outPort.actualRate = 0;
                    return;
                }
                NodePort.Status worstStatus = NodePort.Status.OK;
                double shellScale = 1.0;
                NodePort shellIn = null, shellOut = null;
                for(NodePort p : node.inputPorts)if(p.id.startsWith("in:shell:"))shellIn = p;
                for(NodePort p : node.outputPorts)if(p.id.startsWith("out:shell:"))shellOut = p;
                if(shellIn!=null){
                    if(linkedInputRates.containsKey(shellIn.id)){
                        double supplied = linkedInputRates.get(shellIn.id);
                        shellIn.actualRate = supplied;
                        if(shellIn.rate<=0){
                            shellScale = 0.0;
                            shellIn.status = supplied>0.05?NodePort.Status.BOTTLENECKED:NodePort.Status.OK;
                        }else if(supplied>shellIn.maxRate+0.05){
                            shellScale = 1.0;
                            shellIn.status = NodePort.Status.BOTTLENECKED;
                            worstStatus = worse(worstStatus, NodePort.Status.BOTTLENECKED);
                        }else if(supplied<shellIn.rate-0.05){
                            shellScale = Math.max(0.0, supplied/shellIn.rate);
                            shellIn.status = supplied<=0.001?NodePort.Status.BOTTLENECKED:NodePort.Status.UNDERFED;
                            worstStatus = worse(worstStatus, shellIn.status);
                        }else{
                            shellIn.status = NodePort.Status.OK;
                        }
                    }else{
                        shellIn.actualRate = shellIn.rate;
                        shellIn.status = NodePort.Status.UNLINKED;
                    }
                }
                double weightedNetScale = 0;
                double totalNetWeight = 0;
                for(int i = 0; i<hx.networks.size(); i++){
                    TubeNetwork net = hx.networks.get(i);
                    if(!net.active||net.recipe==null||!(net.recipe.definition instanceof NCPFLegacyRecipeElement))continue;
                    NCPFLegacyRecipeElement netDef = (NCPFLegacyRecipeElement)net.recipe.definition;
                    List<NCPFElementStack> ins = sortedStacks(netDef.inputs);
                    List<NCPFElementStack> outs = sortedStacks(netDef.outputs);
                    NodePort inPort = ins.isEmpty()?null:node.getInputPort("in:net"+i+":"+ins.get(0).definition.getName());
                    NodePort outPort = outs.isEmpty()?null:node.getOutputPort("out:net"+i+":"+outs.get(0).definition.getName());
                    double netScale = shellScale;
                    if(inPort!=null){
                        if(linkedInputRates.containsKey(inPort.id)){
                            double supplied = linkedInputRates.get(inPort.id);
                            inPort.actualRate = supplied;
                            if(inPort.rate<=0){
                                netScale = 0.0;
                                inPort.status = supplied>0.05?NodePort.Status.BOTTLENECKED:NodePort.Status.OK;
                            }else if(supplied>inPort.maxRate+0.05){
                                inPort.status = NodePort.Status.BOTTLENECKED;
                                worstStatus = worse(worstStatus, NodePort.Status.BOTTLENECKED);
                            }else if(supplied<inPort.rate-0.05){
                                netScale = Math.min(shellScale, Math.max(0.0, supplied/inPort.rate));
                                inPort.status = supplied<=0.001?NodePort.Status.BOTTLENECKED:NodePort.Status.OK;
                                if(supplied<=0.001)worstStatus = worse(worstStatus, NodePort.Status.BOTTLENECKED);
                            }else{
                                inPort.status = NodePort.Status.OK;
                            }
                        }else{
                            inPort.actualRate = inPort.rate*shellScale;
                            inPort.status = NodePort.Status.UNLINKED;
                        }
                    }
                    if(outPort!=null)outPort.actualRate = outPort.rate*netScale;
                    weightedNetScale += netScale*Math.max(1.0, net.shellOutputRate);
                    totalNetWeight += Math.max(1.0, net.shellOutputRate);
                }
                double effectiveShellOutScale = totalNetWeight>0?(weightedNetScale/totalNetWeight):shellScale;
                if(shellOut!=null)shellOut.actualRate = shellOut.rate*effectiveShellOutScale;
                node.throughputScale = effectiveShellOutScale;
                node.overallStatus = worstStatus;
            }
        });
        // Overhaul Distiller Adapter
        register(OverhaulDistiller.class, new MultiblockIOAdapter<OverhaulDistiller>(){
            @Override
            public void populatePorts(OverhaulDistiller distiller, GraphNode node){
                node.inputPorts.clear();
                node.outputPorts.clear();
                if(!distiller.isCalculated())distiller.recalculate();
                if(distiller.recipe==null||!(distiller.recipe.definition instanceof NCPFLegacyRecipeElement))return;
                NCPFLegacyRecipeElement recipeDef = (NCPFLegacyRecipeElement)distiller.recipe.definition;
                double batchesPerTick = (distiller.structureValid&&distiller.processTime>0)?(1.0/distiller.processTime):0.0;
                for(NCPFElementStack stack : sortedStacks(recipeDef.inputs)){
                    if(stack.amount<=0)continue;
                    double rate = batchesPerTick*stack.amount;
                    Image tex = findElementTexture(distiller.getConfiguration(), stack.definition, null);
                    String name = findElementDisplayName(distiller.getConfiguration(), stack.definition);
                    NodePort port = new NodePort("in:"+stack.definition.getName(), NodePort.Direction.INPUT,
                            stack.definition, name, unitFor(stack.definition), rate, rate, tex);
                    port.optional = true;
                    node.inputPorts.add(port);
                }
                for(NCPFElementStack stack : sortedStacks(recipeDef.outputs)){
                    if(stack.amount<=0)continue;
                    double rate = batchesPerTick*stack.amount;
                    Image tex = findElementTexture(distiller.getConfiguration(), stack.definition, null);
                    String name = findElementDisplayName(distiller.getConfiguration(), stack.definition);
                    NodePort port = new NodePort("out:"+stack.definition.getName(), NodePort.Direction.OUTPUT,
                            stack.definition, name, unitFor(stack.definition), rate, rate, tex);
                    node.outputPorts.add(port);
                }
                NodePort rfIn = new NodePort("in:rf", NodePort.Direction.INPUT, NodePort.RF_RESOURCE,
                        "Power Draw", "RF/t", Math.max(0, distiller.processPower), Double.MAX_VALUE, null);
                rfIn.connectable = true;
                rfIn.optional = true;
                rfIn.color = new Color(210, 120, 45, 255);
                node.inputPorts.add(rfIn);
            }
            @Override
            public void evaluate(OverhaulDistiller distiller, GraphNode node, Map<String, Double> linkedInputRates){
                if(!distiller.isCalculated())distiller.recalculate();
                if(!distiller.structureValid){
                    node.overallStatus = NodePort.Status.BOTTLENECKED;
                    node.diagnostics.add(new NodeDiagnostic(NodeDiagnostic.Severity.ERROR,
                            distiller.errors.isEmpty()?"Invalid distiller":distiller.errors.get(0)));
                    for(NodePort outPort : node.outputPorts)outPort.actualRate = 0;
                    return;
                }
                double scale = 1.0;
                NodePort.Status worstStatus = NodePort.Status.OK;
                for(NodePort inPort : node.inputPorts){
                    if(!inPort.connectable||"in:rf".equals(inPort.id))continue;
                    if(linkedInputRates.containsKey(inPort.id)){
                        double supplied = linkedInputRates.get(inPort.id);
                        inPort.actualRate = supplied;
                        double tol = Math.max(1e-9, inPort.rate*1e-3);
                        if(inPort.rate<=0){
                            inPort.status = supplied>1e-6?NodePort.Status.BOTTLENECKED:NodePort.Status.OK;
                        }else if(supplied<inPort.rate-tol){
                            scale = Math.min(scale, Math.max(0.0, supplied/inPort.rate));
                            inPort.status = supplied<=1e-9?NodePort.Status.BOTTLENECKED:NodePort.Status.UNDERFED;
                            worstStatus = worse(worstStatus, inPort.status);
                        }else if(supplied>inPort.maxRate+tol){
                            inPort.status = NodePort.Status.BOTTLENECKED;
                            worstStatus = worse(worstStatus, NodePort.Status.BOTTLENECKED);
                        }else{
                            inPort.status = NodePort.Status.OK;
                        }
                    }else{
                        inPort.actualRate = inPort.rate;
                        inPort.status = NodePort.Status.UNLINKED;
                    }
                }
                double nominalPower = Math.max(0, distiller.processPower);
                double materialScale = scale;
                NodePort rfIn = node.getInputPort("in:rf");
                if(rfIn!=null){
                    double neededPower = nominalPower*materialScale;
                    rfIn.rate = neededPower;
                    rfIn.maxRate = Double.MAX_VALUE;
                    if(linkedInputRates.containsKey(rfIn.id)){
                        double suppliedRF = linkedInputRates.get(rfIn.id);
                        double rfTol = Math.max(1e-6, neededPower*1e-3);
                        if(neededPower>1e-9&&suppliedRF<neededPower-rfTol){
                            double powerScale = nominalPower>0?Math.max(0.0, suppliedRF/nominalPower):0.0;
                            scale = Math.min(scale, powerScale);
                            rfIn.actualRate = Math.max(0.0, suppliedRF);
                            rfIn.status = suppliedRF<=1e-6?NodePort.Status.BOTTLENECKED:NodePort.Status.UNDERFED;
                            worstStatus = worse(worstStatus, rfIn.status);
                        }else{
                            rfIn.actualRate = neededPower;
                            rfIn.status = NodePort.Status.OK;
                        }
                    }else{
                        rfIn.actualRate = neededPower;
                        rfIn.status = NodePort.Status.UNLINKED;
                    }
                }
                for(NodePort outPort : node.outputPorts)outPort.actualRate = outPort.rate*scale;
                node.throughputScale = scale;
                node.powerOutputRF = -nominalPower*scale;
                node.overallStatus = worstStatus;
            }
        });
    }
    static NCPFElementDefinition deriveDepletedFuel(NCPFElementDefinition fuelDef){
        if(fuelDef instanceof NCPFOredictElement){
            String ore = ((NCPFOredictElement)fuelDef).oredict;
            if(ore!=null&&ore.startsWith("ingot")&&!ore.startsWith("ingotDepleted")){
                return new NCPFOredictElement("ingotDepleted"+ore.substring("ingot".length()));
            }
        }
        if(fuelDef instanceof NCPFLegacyFluidElement){
            String fl = ((NCPFLegacyFluidElement)fuelDef).name;
            if(fl!=null&&fl.startsWith("fuel_")&&!fl.startsWith("depleted_")){
                return new NCPFLegacyFluidElement("depleted_"+fl);
            }
        }
        return null;
    }
    static NodePort.Status worse(NodePort.Status a, NodePort.Status b){
        return severityRank(b)>severityRank(a)?b:a;
    }
    static int severityRank(NodePort.Status s){
        switch(s){
            case BOTTLENECKED:return 4;
            case OVERLOADED:return 3;
            case UNDERFED:return 2;
            case OK:return 1;
            default:return 0;
        }
    }
}
