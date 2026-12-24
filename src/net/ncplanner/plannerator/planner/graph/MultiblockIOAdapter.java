package net.ncplanner.plannerator.planner.graph;
import com.thizthizzydizzy.dizzyengine.graphics.image.Color;
import com.thizthizzydizzy.dizzyengine.graphics.image.Image;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.ncplanner.plannerator.multiblock.Multiblock;
import net.ncplanner.plannerator.multiblock.overhaul.condenser.OverhaulCondenser;
import net.ncplanner.plannerator.multiblock.overhaul.distiller.OverhaulDistiller;
import net.ncplanner.plannerator.multiblock.overhaul.electrolyzer.OverhaulElectrolyzer;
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
import net.ncplanner.plannerator.ncpf.element.NCPFLegacyRecipeElement;
import net.ncplanner.plannerator.ncpf.element.NCPFListElement;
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
                    String dn = elem.getDisplayName();
                    if(dn!=null&&!dn.isEmpty()&&!dn.equals(def.toString())&&!dn.contains("_"))return dn;
                }
            }
        }
        return formatFluidName(def);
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
                        if(inPort.rate>0&&supplied<inPort.rate-0.05){
                            double ratio = Math.max(0, supplied/inPort.rate);
                            scale = Math.min(scale, ratio);
                            inPort.status = supplied<=0.001?NodePort.Status.BOTTLENECKED:NodePort.Status.UNDERFED;
                            worstStatus = worse(worstStatus, inPort.status);
                            node.diagnostics.add(new NodeDiagnostic(
                                    supplied<=0.001?NodeDiagnostic.Severity.ERROR:NodeDiagnostic.Severity.WARNING,
                                    "Insufficient "+inPort.displayName+" ("+formatNumber(supplied)+"/"+formatNumber(inPort.rate)+" mb/t)",
                                    inPort.id));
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
                // Non-connectable RF output entry
                NodePort rfPort = new NodePort("out:rf", NodePort.Direction.OUTPUT, null,
                        "RF", "RF/t", Math.max(0, turbine.getTotalOutput()), Math.max(0, turbine.getTotalOutput()), null);
                rfPort.connectable = false;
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
                    if(!outPort.connectable&&"out:rf".equals(outPort.id)){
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
                // Non-connectable RF consumption input
                NodePort rfIn = new NodePort("in:rf", NodePort.Direction.INPUT, null,
                        "RF", "RF/t", Math.max(0, elec.processPower), Math.max(0, elec.processPower), null);
                rfIn.connectable = false;
                rfIn.color = new Color(210, 50, 45, 255);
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
                    if(!inPort.connectable)continue;
                    if(linkedInputRates.containsKey(inPort.id)){
                        double supplied = linkedInputRates.get(inPort.id);
                        inPort.actualRate = supplied;
                        if(inPort.rate<=0){
                            inPort.status = supplied>0.05?NodePort.Status.BOTTLENECKED:NodePort.Status.OK;
                        }else if(supplied<inPort.rate-0.05){
                            processScale = Math.min(processScale, Math.max(0.0, supplied/inPort.rate));
                            inPort.status = supplied<=0.001?NodePort.Status.BOTTLENECKED:NodePort.Status.UNDERFED;
                            worstStatus = worse(worstStatus, inPort.status);
                        }else if(supplied>inPort.maxRate+0.05){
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
                node.throughputScale = fillLevel*processScale;
                for(NodePort outPort : node.outputPorts){
                    outPort.actualRate = outPort.rate*processScale;
                }
                NodePort rfIn = node.getInputPort("in:rf");
                if(rfIn!=null){
                    rfIn.rate = Math.max(0, elec.processPower);
                    rfIn.maxRate = rfIn.rate;
                    rfIn.actualRate = rfIn.rate*processScale;
                    rfIn.status = NodePort.Status.OK;
                }
                node.powerOutputRF = -Math.max(0, elec.processPower)*processScale;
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
                        if(inPort.rate>0&&supplied<inPort.rate-0.05){
                            scale = Math.min(scale, Math.max(0.0, supplied/inPort.rate));
                            inPort.status = supplied<=0.001?NodePort.Status.BOTTLENECKED:NodePort.Status.UNDERFED;
                            worstStatus = worse(worstStatus, inPort.status);
                            node.diagnostics.add(new NodeDiagnostic(
                                    supplied<=0.001?NodeDiagnostic.Severity.ERROR:NodeDiagnostic.Severity.WARNING,
                                    "Insufficient "+inPort.displayName+" ("+formatNumber(supplied)+"/"+formatNumber(inPort.rate)+" mb/t)",
                                    inPort.id));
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
                NodePort rfIn = new NodePort("in:rf", NodePort.Direction.INPUT, null,
                        "RF", "RF/t", Math.max(0, distiller.processPower), Math.max(0, distiller.processPower), null);
                rfIn.connectable = false;
                rfIn.color = new Color(210, 50, 45, 255);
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
                    if(!inPort.connectable)continue;
                    if(linkedInputRates.containsKey(inPort.id)){
                        double supplied = linkedInputRates.get(inPort.id);
                        inPort.actualRate = supplied;
                        if(inPort.rate<=0){
                            inPort.status = supplied>0.05?NodePort.Status.BOTTLENECKED:NodePort.Status.OK;
                        }else if(supplied<inPort.rate-0.05){
                            scale = Math.min(scale, Math.max(0.0, supplied/inPort.rate));
                            inPort.status = supplied<=0.001?NodePort.Status.BOTTLENECKED:NodePort.Status.UNDERFED;
                            worstStatus = worse(worstStatus, inPort.status);
                        }else if(supplied>inPort.maxRate+0.05){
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
                for(NodePort outPort : node.outputPorts)outPort.actualRate = outPort.rate*scale;
                NodePort rfIn = node.getInputPort("in:rf");
                if(rfIn!=null){
                    rfIn.rate = Math.max(0, distiller.processPower);
                    rfIn.maxRate = rfIn.rate;
                    rfIn.actualRate = rfIn.rate*scale;
                    rfIn.status = NodePort.Status.OK;
                }
                node.throughputScale = scale;
                node.powerOutputRF = -Math.max(0, distiller.processPower)*scale;
                node.overallStatus = worstStatus;
            }
        });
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
