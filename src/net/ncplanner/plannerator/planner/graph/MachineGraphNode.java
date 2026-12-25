package net.ncplanner.plannerator.planner.graph;
import com.thizthizzydizzy.dizzyengine.graphics.image.Color;
import com.thizthizzydizzy.dizzyengine.graphics.image.Image;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.ncplanner.plannerator.ncpf.NCPFElement;
import net.ncplanner.plannerator.ncpf.NCPFElementStack;
import net.ncplanner.plannerator.ncpf.element.NCPFElementDefinition;
import net.ncplanner.plannerator.ncpf.element.NCPFFluidElement;
import net.ncplanner.plannerator.ncpf.element.NCPFFluidTagElement;
import net.ncplanner.plannerator.ncpf.element.NCPFLegacyFluidElement;
import net.ncplanner.plannerator.ncpf.element.NCPFLegacyRecipeElement;
import net.ncplanner.plannerator.ncpf.element.NCPFListElement;
import net.ncplanner.plannerator.ncpf.element.NCPFStackListElement;
import net.ncplanner.plannerator.ncpf.module.NCPFMachineRecipesModule;
import net.ncplanner.plannerator.ncpf.module.NCPFRecipeProcessingModule;
import net.ncplanner.plannerator.planner.Core;
import net.ncplanner.plannerator.planner.FormattedText;
import net.ncplanner.plannerator.multiblock.configuration.TextureManager;
/**
 * Processing graph node backed by an extensible NCPF machine recipe
 * from {@link NCPFMachineRecipesModule} (e.g. NuclearCraft machines,
 * vanilla crafting, Immersive Engineering machines, or addon machines).
 */
public class MachineGraphNode extends GraphNode{
    public String machineId;
    public int recipeIndex;
    public NCPFElement recipe;
    public int machineCount = 1;
    public int speedUpgrades = 0;
    public int energyUpgrades = 0;
    public double powerDrawRF = 0;
    private static Image speedUpgradeIcon;
    private static Image energyUpgradeIcon;
    private static boolean upgradeIconsLoaded = false;
    private final List<NCPFElementStack> cachedInputs = new ArrayList<>();
    private final List<NCPFElementStack> cachedOutputs = new ArrayList<>();
    public MachineGraphNode(String machineId, int recipeIndex, NCPFElement recipe){
        super();
        this.machineId = machineId;
        this.recipeIndex = recipeIndex;
        this.recipe = recipe;
    }
    public static Image getSpeedUpgradeIcon(){
        ensureUpgradeIcons();
        return speedUpgradeIcon;
    }
    public static Image getEnergyUpgradeIcon(){
        ensureUpgradeIcons();
        return energyUpgradeIcon;
    }
    private static void ensureUpgradeIcons(){
        if(upgradeIconsLoaded)return;
        upgradeIconsLoaded = true;
        try{
            speedUpgradeIcon = TextureManager.getImage("overhaul/item/upgrade_speed");
            energyUpgradeIcon = TextureManager.getImage("overhaul/item/upgrade_energy");
        }catch(Exception ignored){}
    }
    public boolean supportsUpgrades(){
        return machineId!=null&&machineId.startsWith("nuclearcraft:")&&getRecipeTime(recipe)>0;
    }
    public double getSpeedMultiplier(){
        if(!supportsUpgrades())return 1.0;
        int s = Math.max(0, Math.min(64, speedUpgrades));
        return 1.0+s;
    }
    public double getPowerMultiplier(){
        if(!supportsUpgrades())return 1.0;
        int s = Math.max(0, Math.min(64, speedUpgrades));
        int e = Math.max(0, Math.min(s, energyUpgrades));
        double S = 1.0+s;
        double E = 1.0+e;
        return (S*S)/E;
    }
    public double getEffectiveTime(){
        float base = getRecipeTime(recipe);
        if(base<=0)return 0;
        return base/getSpeedMultiplier();
    }
    public double getEffectivePower(){
        float base = getRecipePower(recipe);
        if(base<=0)return 0;
        return Math.ceil(base*getPowerMultiplier());
    }
    public boolean hasVisibleUpgrades(){
        return supportsUpgrades()&&(speedUpgrades>0||energyUpgrades>0);
    }
    public static class MachineSizing{
        public final int machineCount;
        public final int speedUpgrades;
        public final int energyUpgrades;
        public MachineSizing(int machineCount, int speedUpgrades, int energyUpgrades){
            this.machineCount = machineCount;
            this.speedUpgrades = speedUpgrades;
            this.energyUpgrades = energyUpgrades;
        }
        public boolean matches(MachineGraphNode node){
            return node.machineCount==machineCount
                    &&node.speedUpgrades==speedUpgrades
                    &&node.energyUpgrades==energyUpgrades;
        }
        public String describe(boolean supportsUpgrades){
            if(!supportsUpgrades||(speedUpgrades==0&&energyUpgrades==0)){
                return machineCount+"x";
            }
            return machineCount+"x ("+speedUpgrades+" Spd, "+energyUpgrades+" Eng)";
        }
    }
    /**
     * Computes the optimal machine count and upgrades for a required crafts/tick rate,
     * ALWAYS preferring Speed + Energy upgrades (up to 64 each) over adding extra machines.
     */
    public MachineSizing computeOptimalSizing(double requiredCraftsPerTick){
        float baseTime = getRecipeTime(recipe);
        if(baseTime<=0||requiredCraftsPerTick<=1e-12){
            return new MachineSizing(1, 0, 0);
        }
        double totalSpeedFactor = requiredCraftsPerTick*baseTime;
        if(!supportsUpgrades()){
            int count = Math.max(1, (int)Math.ceil(totalSpeedFactor-1e-9));
            return new MachineSizing(count, 0, 0);
        }
        // Max speed multiplier of a single NC machine is 1 + 64 = 65
        int count = Math.max(1, (int)Math.ceil((totalSpeedFactor-1e-9)/65.0));
        double perMachineFactor = totalSpeedFactor/count;
        int spd = Math.max(0, Math.min(64, (int)Math.ceil(perMachineFactor-1e-9)-1));
        // Matching energy upgrades up to speed upgrades minimizes RF/t draw: (1+s)^2/(1+e)
        int eng = spd;
        return new MachineSizing(count, spd, eng);
    }
    public double getNominalCraftsPerTick(){
        double time = getEffectiveTime();
        if(time<=0)return 1.0/20.0;
        return Math.max(1, machineCount)/time;
    }
    public double getRequiredCraftsForOutput(String outputPortId, double demandedRate){
        if(demandedRate<=1e-12)return 0;
        for(int i = 0; i<outputPorts.size()&&i<cachedOutputs.size(); i++){
            if(outputPorts.get(i).id.equals(outputPortId)){
                int amt = cachedOutputs.get(i).amount;
                if(amt>0)return demandedRate/amt;
            }
        }
        return 0;
    }
    public double getDemandedCraftsPerTick(){
        double req = 0;
        for(int i = 0; i<outputPorts.size()&&i<cachedOutputs.size(); i++){
            NodePort p = outputPorts.get(i);
            int amt = cachedOutputs.get(i).amount;
            if(amt>0&&p.demandedRate>0){
                req = Math.max(req, p.demandedRate/amt);
            }
        }
        return req;
    }
    public List<NCPFElementStack> getCachedInputs(){
        return cachedInputs;
    }
    public List<NCPFElementStack> getCachedOutputs(){
        return cachedOutputs;
    }
    public NCPFMachineRecipesModule.MachineEntry getMachineEntry(){
        if(Core.project==null)return null;
        NCPFMachineRecipesModule mod = Core.project.getMachineRecipes();
        return mod!=null?mod.machines.get(machineId):null;
    }
    public String getMachineDisplayName(){
        NCPFMachineRecipesModule.MachineEntry entry = getMachineEntry();
        if(entry!=null)return entry.getDisplayName(machineId);
        return NCPFMachineRecipesModule.formatMachineId(machineId);
    }
    public static List<NCPFElementStack> getRecipeInputs(NCPFElement recipe){
        if(recipe==null)return new ArrayList<>();
        NCPFRecipeProcessingModule proc = recipe.getModule(NCPFRecipeProcessingModule::new);
        if(proc!=null&&proc.inputs!=null&&!proc.inputs.isEmpty()){
            return new ArrayList<>(proc.inputs);
        }
        if(recipe.definition instanceof NCPFLegacyRecipeElement){
            return MultiblockIOAdapter.sortedStacks(((NCPFLegacyRecipeElement)recipe.definition).inputs);
        }
        return new ArrayList<>();
    }
    public static List<NCPFElementStack> getRecipeOutputs(NCPFElement recipe){
        if(recipe==null)return new ArrayList<>();
        NCPFRecipeProcessingModule proc = recipe.getModule(NCPFRecipeProcessingModule::new);
        if(proc!=null&&proc.outputs!=null&&!proc.outputs.isEmpty()){
            return new ArrayList<>(proc.outputs);
        }
        if(recipe.definition instanceof NCPFLegacyRecipeElement){
            return MultiblockIOAdapter.sortedStacks(((NCPFLegacyRecipeElement)recipe.definition).outputs);
        }
        return new ArrayList<>();
    }
    public static float getRecipeTime(NCPFElement recipe){
        if(recipe==null)return 0f;
        NCPFRecipeProcessingModule proc = recipe.getModule(NCPFRecipeProcessingModule::new);
        return proc!=null&&proc.time!=null?proc.time:0f;
    }
    public static float getRecipePower(NCPFElement recipe){
        if(recipe==null)return 0f;
        NCPFRecipeProcessingModule proc = recipe.getModule(NCPFRecipeProcessingModule::new);
        return proc!=null&&proc.power!=null?proc.power:0f;
    }
    public static boolean isFluid(NCPFElementDefinition def){
        if(def==null)return false;
        if(def instanceof NCPFLegacyFluidElement||def instanceof NCPFFluidElement||def instanceof NCPFFluidTagElement){
            return true;
        }
        if(def instanceof NCPFListElement){
            NCPFListElement list = (NCPFListElement)def;
            if(!list.elements.isEmpty())return isFluid(list.elements.get(0));
        }
        if(def instanceof NCPFStackListElement){
            NCPFStackListElement list = (NCPFStackListElement)def;
            if(!list.elements.isEmpty())return isFluid(list.elements.get(0).definition);
        }
        return false;
    }
    public static String getUnitFor(NCPFElementDefinition def){
        return isFluid(def)?"mb/t":"items/t";
    }
    public static String getRecipeDisplayName(NCPFElement recipe){
        if(recipe==null)return "No Recipe";
        return recipe.getDisplayName();
    }
    @Override
    public String getTitle(){
        String name = getMachineDisplayName();
        float time = getRecipeTime(recipe);
        if(time>0&&machineCount>1)return machineCount+"x "+name;
        return name;
    }
    @Override
    public String getSubtitle(){
        return getRecipeDisplayName(recipe);
    }
    @Override
    public Image getIcon(){
        NCPFMachineRecipesModule.MachineEntry entry = getMachineEntry();
        return entry!=null?entry.getTexture():null;
    }
    @Override
    public void refreshPorts(){
        inputPorts.clear();
        outputPorts.clear();
        cachedInputs.clear();
        cachedOutputs.clear();
        if(recipe==null)return;
        cachedInputs.addAll(getRecipeInputs(recipe));
        cachedOutputs.addAll(getRecipeOutputs(recipe));
        double time = getEffectiveTime();
        double power = getEffectivePower();
        boolean instant = time<=0;
        double craftsPerTick = instant?(1.0/20.0):(Math.max(1, machineCount)/time);
        for(int i = 0; i<cachedInputs.size(); i++){
            NCPFElementStack stack = cachedInputs.get(i);
            if(stack==null||stack.definition==null)continue;
            String portId = "in:"+i+":"+stack.definition.getName();
            String unit = getUnitFor(stack.definition);
            double rate = stack.amount*craftsPerTick;
            double maxRate = instant?Double.MAX_VALUE:rate;
            Image tex = MultiblockIOAdapter.findElementTexture(Core.project!=null?Core.project.conglomeration:null, stack.definition, null);
            String name = MultiblockIOAdapter.findElementDisplayName(Core.project!=null?Core.project.conglomeration:null, stack.definition);
            NodePort port = new NodePort(portId, NodePort.Direction.INPUT, stack.definition, name, unit, rate, maxRate, tex);
            port.optional = true;
            inputPorts.add(port);
        }
        if(power>0){
            double totalPower = power*Math.max(1, machineCount);
            NodePort rfPort = new NodePort("in:rf_draw", NodePort.Direction.INPUT, NodePort.RF_RESOURCE,
                    "Power Draw", "RF/t", totalPower, Double.MAX_VALUE, null);
            rfPort.connectable = true;
            rfPort.optional = true;
            rfPort.color = new Color(210, 120, 45, 255);
            inputPorts.add(rfPort);
        }
        for(int i = 0; i<cachedOutputs.size(); i++){
            NCPFElementStack stack = cachedOutputs.get(i);
            if(stack==null||stack.definition==null)continue;
            String portId = "out:"+i+":"+stack.definition.getName();
            String unit = getUnitFor(stack.definition);
            double rate = stack.amount*craftsPerTick;
            Image tex = MultiblockIOAdapter.findElementTexture(Core.project!=null?Core.project.conglomeration:null, stack.definition, null);
            String name = MultiblockIOAdapter.findElementDisplayName(Core.project!=null?Core.project.conglomeration:null, stack.definition);
            NodePort port = new NodePort(portId, NodePort.Direction.OUTPUT, stack.definition, name, unit, rate, rate, tex);
            outputPorts.add(port);
        }
    }
    @Override
    public void evaluate(Map<String, Double> linkedInputRates){
        powerDrawRF = 0;
        if(recipe==null){
            overallStatus = NodePort.Status.BOTTLENECKED;
            diagnostics.add(new NodeDiagnostic(NodeDiagnostic.Severity.ERROR, "No recipe selected"));
            return;
        }
        double time = getEffectiveTime();
        double power = getEffectivePower();
        boolean instant = time<=0;
        boolean anyLinked = false;
        for(NodePort inPort : inputPorts){
            if(inPort.connectable&&linkedInputRates.containsKey(inPort.id)){
                anyLinked = true;
                break;
            }
        }
        if(instant){
            double demandedCrafts = getDemandedCraftsPerTick();
            double craftsPerTick = demandedCrafts>1e-12?demandedCrafts:(1.0/20.0);
            if(anyLinked){
                double minCrafts = Double.MAX_VALUE;
                for(int i = 0; i<inputPorts.size()&&i<cachedInputs.size(); i++){
                    NodePort inPort = inputPorts.get(i);
                    NCPFElementStack stack = cachedInputs.get(i);
                    if(linkedInputRates.containsKey(inPort.id)&&stack.amount>0){
                        double supplied = linkedInputRates.get(inPort.id);
                        minCrafts = Math.min(minCrafts, supplied/stack.amount);
                    }
                }
                craftsPerTick = minCrafts==Double.MAX_VALUE?0:Math.max(0, minCrafts);
            }
            NodePort.Status worst = anyLinked?NodePort.Status.OK:NodePort.Status.UNLINKED;
            for(int i = 0; i<inputPorts.size()&&i<cachedInputs.size(); i++){
                NodePort inPort = inputPorts.get(i);
                NCPFElementStack stack = cachedInputs.get(i);
                double needed = stack.amount*craftsPerTick;
                inPort.rate = needed;
                if(linkedInputRates.containsKey(inPort.id)){
                    double supplied = linkedInputRates.get(inPort.id);
                    inPort.actualRate = supplied;
                    if(supplied<=1e-9){
                        inPort.status = NodePort.Status.BOTTLENECKED;
                        worst = MultiblockIOAdapter.worse(worst, inPort.status);
                    }else{
                        inPort.status = NodePort.Status.OK;
                    }
                }else{
                    inPort.actualRate = needed;
                    inPort.status = NodePort.Status.UNLINKED;
                }
            }
            for(int i = 0; i<outputPorts.size()&&i<cachedOutputs.size(); i++){
                NodePort outPort = outputPorts.get(i);
                NCPFElementStack stack = cachedOutputs.get(i);
                outPort.rate = stack.amount*craftsPerTick;
                outPort.actualRate = outPort.rate;
            }
            throughputScale = 1.0;
            overallStatus = worst;
            return;
        }
        double scale = 1.0;
        NodePort.Status worst = anyLinked?NodePort.Status.OK:NodePort.Status.UNLINKED;
        int recommendedCount = Math.max(1, machineCount);
        for(int i = 0; i<inputPorts.size()&&i<cachedInputs.size(); i++){
            NodePort inPort = inputPorts.get(i);
            NCPFElementStack stack = cachedInputs.get(i);
            if(linkedInputRates.containsKey(inPort.id)){
                double supplied = linkedInputRates.get(inPort.id);
                inPort.actualRate = supplied;
                double tol = Math.max(1e-9, inPort.rate*1e-3);
                if(inPort.rate>0&&supplied<inPort.rate-tol){
                    double ratio = Math.max(0, supplied/inPort.rate);
                    scale = Math.min(scale, ratio);
                    inPort.status = supplied<=1e-9?NodePort.Status.BOTTLENECKED:NodePort.Status.UNDERFED;
                    worst = MultiblockIOAdapter.worse(worst, inPort.status);
                }else if(inPort.rate>0&&supplied>inPort.rate+tol){
                    inPort.status = NodePort.Status.OVERLOADED;
                    worst = MultiblockIOAdapter.worse(worst, inPort.status);
                    int needed = (int)Math.ceil((supplied*time)/Math.max(1, stack.amount));
                    recommendedCount = Math.max(recommendedCount, needed);
                    diagnostics.add(new NodeDiagnostic(NodeDiagnostic.Severity.WARNING,
                            "Excess "+inPort.displayName+" (need "+needed+"x machines)", inPort.id));
                }else{
                    inPort.status = NodePort.Status.OK;
                }
            }else{
                inPort.actualRate = inPort.rate;
                inPort.status = NodePort.Status.UNLINKED;
            }
        }
        double nominalPower = power*Math.max(1, machineCount);
        double materialScale = scale;
        NodePort rfPort = getInputPort("in:rf_draw");
        if(rfPort!=null){
            double neededPower = nominalPower*materialScale;
            rfPort.rate = neededPower;
            rfPort.maxRate = Double.MAX_VALUE;
            if(linkedInputRates.containsKey(rfPort.id)){
                double suppliedRF = linkedInputRates.get(rfPort.id);
                double rfTol = Math.max(1e-6, neededPower*1e-3);
                if(neededPower>1e-9&&suppliedRF<neededPower-rfTol){
                    double powerScale = nominalPower>0?Math.max(0, suppliedRF/nominalPower):0;
                    scale = Math.min(scale, powerScale);
                    rfPort.actualRate = Math.max(0, suppliedRF);
                    rfPort.status = suppliedRF<=1e-6?NodePort.Status.BOTTLENECKED:NodePort.Status.UNDERFED;
                    worst = MultiblockIOAdapter.worse(worst, rfPort.status);
                }else{
                    rfPort.actualRate = neededPower;
                    rfPort.status = NodePort.Status.OK;
                }
            }else{
                rfPort.actualRate = neededPower;
                rfPort.status = NodePort.Status.UNLINKED;
            }
        }
        throughputScale = scale;
        powerDrawRF = nominalPower*scale;
        powerOutputRF = -powerDrawRF;
        for(NodePort outPort : outputPorts){
            outPort.actualRate = outPort.rate*scale;
        }
        overallStatus = worst;
    }
    @Override
    public FormattedText getDetailedTooltip(){
        FormattedText ft = new FormattedText();
        ft.addText(getTitle()+"\n");
        ft.addText("Machine: "+machineId+"\n");
        ft.addText("Recipe: "+getSubtitle()+"\n");
        double time = getEffectiveTime();
        double power = getEffectivePower();
        if(time>0){
            ft.addText("Time: "+MultiblockIOAdapter.formatNumber(time)+" t ("+MultiblockIOAdapter.formatNumber(time/20.0)+" s)\n");
            ft.addText("Machines: "+machineCount+"\n");
            if(supportsUpgrades()&&(speedUpgrades>0||energyUpgrades>0)){
                ft.addText("Upgrades: "+speedUpgrades+" Speed, "+energyUpgrades+" Energy\n");
            }
        }else{
            ft.addText("Crafting: Instant\n");
        }
        if(power>0){
            ft.addText("Power: "+MultiblockIOAdapter.formatNumber(powerDrawRF)+" / "+MultiblockIOAdapter.formatNumber(power*machineCount)+" RF/t\n");
        }
        if(!diagnostics.isEmpty()){
            ft.addText("\n");
            for(NodeDiagnostic d : diagnostics){
                ft.addText("["+d.severity+"] "+d.message+"\n");
            }
        }
        return ft;
    }
}
