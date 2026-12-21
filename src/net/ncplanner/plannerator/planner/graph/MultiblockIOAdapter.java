package net.ncplanner.plannerator.planner.graph;
import com.thizthizzydizzy.dizzyengine.MathUtil;
import com.thizthizzydizzy.dizzyengine.graphics.image.Color;
import com.thizthizzydizzy.dizzyengine.graphics.image.Image;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.ncplanner.plannerator.multiblock.Multiblock;
import net.ncplanner.plannerator.multiblock.overhaul.fissionmsr.OverhaulMSR;
import net.ncplanner.plannerator.multiblock.overhaul.fissionsfr.OverhaulSFR;
import net.ncplanner.plannerator.multiblock.overhaul.turbine.OverhaulTurbine;
import net.ncplanner.plannerator.ncpf.NCPFConfigurationContainer;
import net.ncplanner.plannerator.ncpf.NCPFElement;
import net.ncplanner.plannerator.ncpf.NCPFElementStack;
import net.ncplanner.plannerator.ncpf.configuration.NCPFConfiguration;
import net.ncplanner.plannerator.ncpf.element.NCPFElementDefinition;
import net.ncplanner.plannerator.ncpf.element.NCPFLegacyFluidElement;
import net.ncplanner.plannerator.ncpf.element.NCPFLegacyItemElement;
import net.ncplanner.plannerator.ncpf.element.NCPFLegacyRecipeElement;
import net.ncplanner.plannerator.ncpf.element.NCPFOredictElement;
import net.ncplanner.plannerator.planner.ncpf.module.DisplayNameModule;
/**
 * Pluggable adapter that exposes a {@link Multiblock}'s inputs, outputs, and stat evaluation
 * to the processing graph. Future multiblocks (MSR, Heat Exchanger, Condenser, Distiller, etc.)
 * can register their own adapters without modifying the graph engine or UI.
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
            node.summaryLines.add("No graph I/O adapter for "+multiblock.getDefinitionName());
            node.overallStatus = NodePort.Status.UNLINKED;
        }
    };
    static Image findElementTexture(NCPFConfigurationContainer container, NCPFElementDefinition def, Image fallback){
        if(container!=null&&def!=null){
            for(NCPFConfiguration cfg : container.configurations.values()){
                NCPFElement elem = cfg.tryFindElementDetails(def);
                if(elem!=null&&elem.getTexture()!=null)return elem.getTexture();
            }
        }
        return fallback;
    }
    static String findElementDisplayName(NCPFConfigurationContainer container, NCPFElementDefinition def){
        if(container!=null&&def!=null){
            for(NCPFConfiguration cfg : container.configurations.values()){
                NCPFElement elem = cfg.tryFindElementDetails(def);
                if(elem!=null){
                    DisplayNameModule dnMod = elem.getModule(DisplayNameModule::new);
                    if(dnMod!=null&&dnMod.displayName!=null&&!dnMod.displayName.isEmpty()){
                        return dnMod.displayName;
                    }
                }
            }
        }
        return formatElementName(def);
    }
    static String formatElementName(NCPFElementDefinition def){
        if(def instanceof NCPFLegacyItemElement){
            NCPFLegacyItemElement item = (NCPFLegacyItemElement)def;
            String ncName = formatNuclearCraftIsotope(item.name, item.metadata);
            if(ncName!=null)return ncName;
        }
        return formatFluidName(def);
    }
    static String formatNuclearCraftIsotope(String name, Integer meta){
        if(name==null||meta==null||!name.startsWith("nuclearcraft:"))return null;
        String id = name.substring("nuclearcraft:".length());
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
                // Refresh nominal rates in case turbine geometry changed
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
