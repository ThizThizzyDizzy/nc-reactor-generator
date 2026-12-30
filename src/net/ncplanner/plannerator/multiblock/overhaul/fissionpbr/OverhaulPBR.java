package net.ncplanner.plannerator.multiblock.overhaul.fissionpbr;
import com.thizthizzydizzy.dizzyengine.MathUtil;
import com.thizthizzydizzy.dizzyengine.graphics.image.Color;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import net.ncplanner.plannerator.multiblock.BlockPos;
import net.ncplanner.plannerator.multiblock.CuboidalMultiblock;
import net.ncplanner.plannerator.multiblock.Direction;
import net.ncplanner.plannerator.multiblock.Multiblock;
import net.ncplanner.plannerator.multiblock.PartCount;
import net.ncplanner.plannerator.multiblock.editor.Action;
import net.ncplanner.plannerator.multiblock.editor.Decal;
import net.ncplanner.plannerator.multiblock.editor.action.SetblockAction;
import net.ncplanner.plannerator.multiblock.editor.action.SetblocksAction;
import net.ncplanner.plannerator.multiblock.editor.decal.AdjacentModeratorLineDecal;
import net.ncplanner.plannerator.multiblock.editor.decal.BlockInvalidDecal;
import net.ncplanner.plannerator.multiblock.editor.decal.BlockValidDecal;
import net.ncplanner.plannerator.multiblock.editor.decal.CellFluxDecal;
import net.ncplanner.plannerator.multiblock.editor.decal.IrradiatorAdjacentModeratorLineDecal;
import net.ncplanner.plannerator.multiblock.editor.decal.MissingCasingDecal;
import net.ncplanner.plannerator.multiblock.editor.decal.ModeratorActiveDecal;
import net.ncplanner.plannerator.multiblock.editor.decal.NeutronSourceDecal;
import net.ncplanner.plannerator.multiblock.editor.decal.NeutronSourceLineDecal;
import net.ncplanner.plannerator.multiblock.editor.decal.NeutronSourceNoTargetDecal;
import net.ncplanner.plannerator.multiblock.editor.decal.NeutronSourceTargetDecal;
import net.ncplanner.plannerator.multiblock.editor.decal.OverhaulModeratorLineDecal;
import net.ncplanner.plannerator.multiblock.editor.decal.ReflectorAdjacentModeratorLineDecal;
import net.ncplanner.plannerator.multiblock.generator.Priority;
import net.ncplanner.plannerator.multiblock.generator.lite.LiteMultiblock;
import net.ncplanner.plannerator.ncpf.NCPFConfigurationContainer;
import net.ncplanner.plannerator.ncpf.NCPFElement;
import net.ncplanner.plannerator.ncpf.NCPFElementStack;
import net.ncplanner.plannerator.ncpf.NCPFPlacementRule;
import net.ncplanner.plannerator.planner.Core;
import net.ncplanner.plannerator.planner.FormattedText;
import net.ncplanner.plannerator.planner.Pinnable;
import net.ncplanner.plannerator.planner.Queue;
import net.ncplanner.plannerator.planner.StringUtil;
import net.ncplanner.plannerator.planner.Task;
import net.ncplanner.plannerator.planner.editor.suggestion.Suggestion;
import net.ncplanner.plannerator.planner.editor.suggestion.Suggestor;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
import net.ncplanner.plannerator.planner.ncpf.configuration.OverhaulPBRConfiguration;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulPBR.BlockElement;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulPBR.CoolerRecipe;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulPBR.Fuel;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulPBR.IrradiatorRecipe;
import net.ncplanner.plannerator.planner.ncpf.design.OverhaulPBRDesign;
@RegisterWith(module = OverhaulModule.class)
public class OverhaulPBR extends CuboidalMultiblock<Block>{
    public ArrayList<Cluster> clusters = new ArrayList<>();
    private ArrayList<ChamberGroup> chamberGroups = new ArrayList<>();
    public int totalFuelChambers;
    public int totalCooling;
    public int totalHeat;
    public int netHeat;
    public float totalEfficiency;
    public float totalHeatMult;
    public int totalIrradiation;
    public int functionalBlocks;
    public float sparsityMult;
    public ArrayList<NCPFElementStack> totalOutput = new ArrayList<>();
    public float totalTotalOutput;
    public float shutdownFactor;
    private double totalBaseHeat;
    private double totalEffectiveHeat;
    private HashMap<Block, Boolean> shieldsWere = new HashMap<>();
    private ArrayList<ChamberGroup> chamberGroupsWereActive = new ArrayList<>();
    private HashMap<NCPFElement, BlockElement> missingInputPorts = new HashMap<>();
    private HashMap<NCPFElement, BlockElement> missingOutputPorts = new HashMap<>();
    private int calcStep = 0;
    private int calcSubstep = 0;
    private int numControllers;
    private int missingCasings;
    private Task calcCasing;
    private Task openShields;
    private Task buildGroups;
    private Task propogateFlux;
    private Task rePropogateFlux;
    private Task postFluxCalc;
    private Task calcCoolers;
    private Task initChambers;
    private Task buildClusters;
    private Task calcClusters;
    private Task calcStats;
    private Task calcShutdown;
    private Task shutdownCalcCasing;
    private Task shutdownCloseShields;
    private Task shutdownBuildGroups;
    private Task shutdownPropogateFlux;
    private Task shutdownRePropogateFlux;
    private Task shutdownPostFluxCalc;
    private Task shutdownCalcCoolers;
    private Task shutdownInitChambers;
    private Task shutdownBuildClusters;
    private Task shutdownCalcClusters;
    private Task shutdownCalcStats;
    private Task calcPartialShutdown;
    private Task partialShutdownCalcCasing;
    private Task partialShutdownResetShields;
    private Task partialShutdownBuildGroups;
    private Task partialShutdownPropogateFlux;
    private Task partialShutdownRePropogateFlux;
    private Task partialShutdownPostFluxCalc;
    private Task partialShutdownCalcCoolers;
    private Task partialShutdownInitChambers;
    private Task partialShutdownBuildClusters;
    private Task partialShutdownCalcClusters;
    private Task partialShutdownCalcStats;
    private float offOutput;
    public final Queue<Decal> initialFluxDecals = new Queue<>();
    public final Queue<Decal> finalFluxDecals = new Queue<>();
    public final Queue<Decal> shutdownFluxDecals = new Queue<>();
    public OverhaulPBR(){
        this(null);
    }
    public OverhaulPBR(NCPFConfigurationContainer configuration){
        this(configuration, configuration==null?0:configuration.getConfiguration(OverhaulPBRConfiguration::new).boundSize(7), configuration==null?0:configuration.getConfiguration(OverhaulPBRConfiguration::new).boundSize(5), configuration==null?0:configuration.getConfiguration(OverhaulPBRConfiguration::new).boundSize(7));
    }
    public OverhaulPBR(NCPFConfigurationContainer configuration, int x, int y, int z){
        super(configuration, x, y, z);
    }
    @Override
    public OverhaulPBRConfiguration getSpecificConfiguration(){
        NCPFConfigurationContainer conf = getConfiguration();
        if(conf==null)return null;
        return conf.getConfiguration(OverhaulPBRConfiguration::new);
    }
    @Override
    public String getDefinitionName(){
        return "Overhaul PBR";
    }
    @Override
    public OverhaulPBR newInstance(NCPFConfigurationContainer configuration){
        return new OverhaulPBR(configuration);
    }
    @Override
    public Multiblock<Block> newInstance(NCPFConfigurationContainer configuration, int x, int y, int z){
        return new OverhaulPBR(configuration, x, y, z);
    }
    @Override
    public void getAvailableBlocks(List<Block> blocks){
        if(getSpecificConfiguration()==null)return;
        for(BlockElement block : getSpecificConfiguration().blocks){
            blocks.add(new Block(getConfiguration(), null, block));
        }
    }
    @Override
    public int getMinX(){
        return getSpecificConfiguration().settings.minSize;
    }
    @Override
    public int getMinY(){
        return getSpecificConfiguration().settings.minSize;
    }
    @Override
    public int getMinZ(){
        return getSpecificConfiguration().settings.minSize;
    }
    @Override
    public int getMaxX(){
        return getSpecificConfiguration().settings.maxSize;
    }
    @Override
    public int getMaxY(){
        return getSpecificConfiguration().settings.maxSize;
    }
    @Override
    public int getMaxZ(){
        return getSpecificConfiguration().settings.maxSize;
    }
    @Override
    public void genCalcSubtasks(){
        calcCasing = calculateTask.addSubtask(new Task("Calculating Casing"));
        openShields = calculateTask.addSubtask(new Task("Opening Neutron Shields"));
        buildGroups = calculateTask.addSubtask(new Task("Building Chamber Bunches"));
        propogateFlux = calculateTask.addSubtask(new Task("Propogating Neutron Flux"));
        rePropogateFlux = calculateTask.addSubtask(new Task("Re-propogating Neutron Flux"));
        postFluxCalc = calculateTask.addSubtask(new Task("Performing Post-Flux Calculations"));
        calcCoolers = calculateTask.addSubtask(new Task("Calculating Coolers"));
        initChambers = calculateTask.addSubtask(new Task("Initializing Fuel Chambers"));
        buildClusters = calculateTask.addSubtask(new Task("Building Clusters"));
        calcClusters = calculateTask.addSubtask(new Task("Calculating Clusters"));
        calcStats = calculateTask.addSubtask(new Task("Calculating Stats"));
        calcShutdown = calculateTask.addSubtask(new Task("Calculating Shutdown Factor"));
        shutdownCalcCasing = calculateTask.addSubtask(new Task("Calculating Casing"));
        shutdownCloseShields = calcShutdown.addSubtask(new Task("Closing Neutron Shields"));
        shutdownBuildGroups = calcShutdown.addSubtask(new Task("Building Chamber Bunches"));
        shutdownPropogateFlux = calcShutdown.addSubtask(new Task("Propogating Neutron Flux"));
        shutdownRePropogateFlux = calcShutdown.addSubtask(new Task("Re-propogating Neutron Flux"));
        shutdownPostFluxCalc = calcShutdown.addSubtask(new Task("Performing Post-Flux Calculations"));
        shutdownCalcCoolers = calcShutdown.addSubtask(new Task("Calculating Coolers"));
        shutdownInitChambers = calcShutdown.addSubtask(new Task("Initializing Fuel Chambers"));
        shutdownBuildClusters = calcShutdown.addSubtask(new Task("Building Clusters"));
        shutdownCalcClusters = calcShutdown.addSubtask(new Task("Calculating Clusters"));
        shutdownCalcStats = calcShutdown.addSubtask(new Task("Calculating Stats"));
        calcPartialShutdown = calculateTask.addSubtask(new Task("Calculating Partial Shutdown"));
        partialShutdownCalcCasing = calculateTask.addSubtask(new Task("Calculating Casing"));
        partialShutdownResetShields = calcPartialShutdown.addSubtask(new Task("Resetting Neutron Shields"));
        partialShutdownBuildGroups = calcPartialShutdown.addSubtask(new Task("Building Chamber Bunches"));
        partialShutdownPropogateFlux = calcPartialShutdown.addSubtask(new Task("Propogating Neutron Flux"));
        partialShutdownRePropogateFlux = calcPartialShutdown.addSubtask(new Task("Re-propogating Neutron Flux"));
        partialShutdownPostFluxCalc = calcPartialShutdown.addSubtask(new Task("Performing Post-Flux Calculations"));
        partialShutdownCalcCoolers = calcPartialShutdown.addSubtask(new Task("Calculating Coolers"));
        partialShutdownInitChambers = calcPartialShutdown.addSubtask(new Task("Initializing Fuel Chambers"));
        partialShutdownBuildClusters = calcPartialShutdown.addSubtask(new Task("Building Clusters"));
        partialShutdownCalcClusters = calcPartialShutdown.addSubtask(new Task("Calculating Clusters"));
        partialShutdownCalcStats = calcPartialShutdown.addSubtask(new Task("Calculating Stats"));
    }
    private void calcCasingStep(boolean addDecals){
        numControllers = missingCasings = 0;
        missingInputPorts.clear();
        missingOutputPorts.clear();
        forEachCasingPosition((pos) -> {
            Block block = getBlock(pos);
            if(block==null||!block.isCasing()){
                missingCasings++;
                if(addDecals)decals.enqueue(new MissingCasingDecal(pos));
            }
            if(block!=null&&block.isCasing()){
                if(block.isController()){
                    numControllers++;
                }
                if(block.template.neutronSource!=null){
                    boolean hasTarget = false;
                    for(Direction d : Direction.values()){
                        int i = 0;
                        while(true){
                            i++;
                            if(!contains(block.pos.offset(d, i)))break;
                            Block b = getBlock(block.pos.offset(d, i));
                            if(b==null)continue;//air
                            if(b.isFuelChamber()){
                                hasTarget = true;
                                float eff = block.template.neutronSource.efficiency;
                                if(b.source==null||eff>b.sourceEfficiency){
                                    b.source = block;
                                    b.sourceEfficiency = eff;
                                }
                                if(addDecals){
                                    decals.enqueue(new NeutronSourceTargetDecal(block.pos, d));
                                    for(int j = 1; j<i; j++){
                                        decals.enqueue(new NeutronSourceLineDecal(block.pos.offset(d, j), d));
                                    }
                                    decals.enqueue(new NeutronSourceDecal(b.pos, d.getOpposite()));
                                }
                            }
                            if(b.template.blocksLOS())break;
                        }
                    }
                    if(!hasTarget){
                        if(addDecals)decals.enqueue(new NeutronSourceNoTargetDecal(block.pos));
                        return;
                    }
                }
                block.casingValid = true;
                if(addDecals)decals.enqueue(new BlockValidDecal(pos));
            }
        });
    }
    private void buildChamberGroups(List<Block> allBlocks, Task task){
        chamberGroups.clear();
        for(Block b : allBlocks)b.chamberGroup = null;
        for(int i = 0; i<allBlocks.size(); i++){
            Block block = allBlocks.get(i);
            ChamberGroup group = getChamberGroup(block);
            if(group==null)continue;
            if(chamberGroups.contains(group))continue;
            chamberGroups.add(group);
            task.progress = i/(double)allBlocks.size();
        }
        task.finish();
    }
    private void initChambersStep(boolean addDecals, Task task){
        for(int i = 0; i<chamberGroups.size(); i++){
            ChamberGroup group = chamberGroups.get(i);
            int s = group.getSurfaceFactor();
            for(Block block : group.blocks){
                if(block.fuel==null)continue;
                double c = block.fuel.stats.criticality;
                double eFlux = (1.0+MathUtil.exp(-2.0*c))/(1.0+MathUtil.exp(2.0*(group.neutronFlux/(double)s-2.0*c)));
                float qi = block.lineEfficiencyCount==0?0f:(block.lineEfficiencySum/block.lineEfficiencyCount);
                float si = block.source==null?1f:block.sourceEfficiency;
                block.positionalEfficiency = qi;
                block.efficiency = (float)(block.fuel.stats.efficiency*si*qi*eFlux);
                if(addDecals&&group.isActive())decals.enqueue(new BlockValidDecal(block.pos));
            }
            task.progress = i/(double)chamberGroups.size();
        }
        task.finish();
    }
    private void buildClustersStep(List<Block> allBlocks, Task task){
        for(int i = 0; i<allBlocks.size(); i++){
            Cluster cluster = getCluster(allBlocks.get(i));
            if(cluster==null)continue;
            synchronized(clusters){
                if(clusters.contains(cluster))continue;
                clusters.add(cluster);
            }
            task.progress = i/(double)allBlocks.size();
        }
        task.finish();
    }
    private void calcClustersStep(Task task){
        synchronized(clusters){
            for(int i = 0; i<clusters.size(); i++){
                Cluster cluster = clusters.get(i);
                int fuelChambers = 0;
                ArrayList<ChamberGroup> alreadyProcessedGroups = new ArrayList<>();
                for(int j = 0; j<cluster.blocks.size(); j++){
                    Block b = cluster.blocks.get(j);
                    if(b.isFuelChamberActive()){
                        if(!alreadyProcessedGroups.contains(b.chamberGroup)){
                            alreadyProcessedGroups.add(b.chamberGroup);
                            ChamberGroup group = b.chamberGroup;
                            int bunchFactor = group.getBunchingFactor();
                            fuelChambers += group.size();
                            for(Block ch : group.blocks){
                                if(ch.fuel==null)continue;
                                int h = ch.fuel.stats.heat;
                                cluster.totalHeat += bunchFactor*h*ch.heatMult;
                                cluster.baseHeat += bunchFactor*h;
                                cluster.effectiveHeat += bunchFactor*h*ch.heatMult*ch.efficiency;
                                cluster.heatMult += bunchFactor*ch.heatMult;
                            }
                        }
                    }
                    if(b.isCoolerActive()){
                        cluster.totalCooling += b.coolerRecipe==null?0:b.coolerRecipe.stats.cooling;
                    }
                    if(b.isShieldActive()){
                        int shieldHeat = (int)Math.floor(b.template.neutronShield.heatPerFlux*b.neutronFlux);
                        cluster.totalHeat += shieldHeat;
                        cluster.effectiveHeat += shieldHeat*b.template.neutronShield.efficiency;
                    }
                    if(b.isIrradiatorActive()){
                        cluster.irradiation += b.neutronFlux;
                        int irrHeat = (int)Math.floor(b.irradiatorRecipe.stats.heat*b.neutronFlux);
                        cluster.totalHeat += irrHeat;
                        cluster.effectiveHeat += irrHeat*b.irradiatorRecipe.stats.efficiency;
                    }
                    task.progress = (i+j/(double)cluster.blocks.size())/(double)clusters.size();
                }
                cluster.heatMult /= fuelChambers;
                if(Double.isNaN(cluster.heatMult))cluster.heatMult = 0;
                cluster.netHeat = cluster.totalHeat-cluster.totalCooling;
                if(cluster.totalCooling==0)cluster.coolingPenaltyMult = 1;
                else
                    cluster.coolingPenaltyMult = Math.min(1, (cluster.totalHeat+getSpecificConfiguration().settings.coolingEfficiencyLeniency)/(float)cluster.totalCooling);
                cluster.effectiveHeat *= cluster.coolingPenaltyMult;
                cluster.efficiency = cluster.baseHeat==0?0f:(float)(cluster.effectiveHeat/cluster.baseHeat);
                if(Double.isNaN(cluster.efficiency))cluster.efficiency = 0;
                totalFuelChambers += fuelChambers;
                totalCooling += cluster.totalCooling;
                totalHeat += cluster.totalHeat;
                netHeat += cluster.netHeat;
                totalBaseHeat += cluster.baseHeat;
                totalEffectiveHeat += cluster.effectiveHeat;
                totalHeatMult += cluster.heatMult*fuelChambers;
                totalIrradiation += cluster.irradiation;
                if(cluster.totalHeat==0)cluster.isConnectedToWall = true;
                task.progress = (i+1)/(double)clusters.size();
            }
        }
        task.finish();
    }
    private void calcOutputStats(List<Block> allBlocks, boolean checkPorts, Task task){
        totalHeatMult /= totalFuelChambers;
        if(Double.isNaN(totalHeatMult))totalHeatMult = 0;
        functionalBlocks = 0;
        if(checkPorts){
            ArrayList<NCPFElement> inputPortRecipes = new ArrayList<>();
            ArrayList<NCPFElement> outputPortRecipes = new ArrayList<>();
            for(int i = 0; i<allBlocks.size(); i++){
                Block block = allBlocks.get(i);
                if(block.template.port==null)continue;
                if(block.getRecipe()!=null){
                    if(block.template.port.output){
                        if(!outputPortRecipes.contains(block.getRecipe()))outputPortRecipes.add(block.getRecipe());
                    }else{
                        if(!inputPortRecipes.contains(block.getRecipe()))inputPortRecipes.add(block.getRecipe());
                    }
                }
                task.progress = i/(double)allBlocks.size()/4;
            }
            for(int i = 0; i<allBlocks.size(); i++){
                Block block = allBlocks.get(i);
                if(block.isFunctional())functionalBlocks++;
                if(block.template.parent!=null)continue;
                // PBR isMissingSorption requires chamber and irradiator ports (cooler ports are optional)
                if((block.isFuelChamber()||block.isIrradiator())&&block.getRecipe()!=null){
                    if(!inputPortRecipes.contains(block.getRecipe()))missingInputPorts.put(block.getRecipe(), block.template);
                    if(!outputPortRecipes.contains(block.getRecipe()))missingOutputPorts.put(block.getRecipe(), block.template);
                }
                task.progress = 0.25+i/(double)allBlocks.size()/4;
            }
        }else{
            for(int i = 0; i<allBlocks.size(); i++){
                Block block = allBlocks.get(i);
                if(block.isFunctional())functionalBlocks++;
                task.progress = i/(double)allBlocks.size()/2;
            }
        }
        int volume = getInternalVolume();
        float threshold = getSpecificConfiguration().settings.sparsityPenaltyThreshold;
        float mult = getSpecificConfiguration().settings.sparsityPenaltyMultiplier;
        sparsityMult = (float)(functionalBlocks/(float)volume>=threshold?1:mult+(1-mult)*Math.sin(Math.PI*functionalBlocks/(2*volume*threshold)));
        totalEfficiency = totalBaseHeat==0?0f:(float)(totalEffectiveHeat*sparsityMult/totalBaseHeat);
        if(Double.isNaN(totalEfficiency))totalEfficiency = 0;
        float heatPerMb = getSpecificConfiguration().settings.coolerCoolantHeatPerMb;
        if(heatPerMb<=0)heatPerMb = 32f;
        synchronized(clusters){
            for(int i = 0; i<clusters.size(); i++){
                Cluster c = clusters.get(i);
                float heatRatio = (c.totalCooling==0||c.totalHeat>=c.totalCooling)?1f:(c.totalHeat/(float)c.totalCooling);
                float heatingSpeed = c.efficiency*sparsityMult*heatRatio;
                for(int j = 0; j<c.blocks.size(); j++){
                    Block b = c.blocks.get(j);
                    if(b.isCoolerActive()&&b.coolerRecipe!=null){
                        int inputAmt = 1;
                        if(!b.coolerRecipe.getRecipeDefinition().inputs.isEmpty()){
                            inputAmt = Math.max(1, b.coolerRecipe.getRecipeDefinition().inputs.iterator().next().amount);
                        }
                        float speed = heatingSpeed*b.coolerRecipe.stats.cooling/(heatPerMb*inputAmt);
                        if(b.coolerRecipe.getRecipeDefinition().outputs.isEmpty()){
                            totalTotalOutput += speed;
                        }else{
                            for(NCPFElementStack output : b.coolerRecipe.getRecipeDefinition().outputs){
                                float amt = speed*output.amount;
                                boolean found = false;
                                for(NCPFElementStack stack : totalOutput){
                                    if(stack.definition.matches(output.definition)){
                                        stack.amount += amt;
                                        found = true;
                                        break;
                                    }
                                }
                                if(!found){
                                    NCPFElementStack st = new NCPFElementStack(output);
                                    st.amount = Math.round(amt);
                                    totalOutput.add(st);
                                }
                                totalTotalOutput += amt;
                            }
                        }
                    }
                    task.progress = 0.5+(i/(double)clusters.size()+j/(double)c.blocks.size()/clusters.size())/2;
                }
                task.progress = 0.5+i/(double)clusters.size()/2;
            }
        }
        task.finish();
    }
    @Override
    public boolean doCalculationStep(List<Block> blocks, boolean addDecals){
        if(calcSubstep>=10000)throw new RuntimeException("Calculation overflow on step "+calcStep+"! (Halted after "+calcSubstep+" iterations)");
        List<Block> allBlocks = getBlocks();
        switch(calcStep){
            //<editor-fold defaultstate="collapsed" desc="Base calculations">
            case 0://calculate casing
                initialFluxDecals.clear();
                finalFluxDecals.clear();
                shutdownFluxDecals.clear();
                calcCasingStep(addDecals);
                calcCasing.finish();
                calcStep++;
                return true;
            case 1://open shields
                shieldsWere.clear();
                chamberGroupsWereActive.clear();
                for(int i = 0; i<allBlocks.size(); i++){
                    Block block = allBlocks.get(i);
                    if(block.template.neutronShield!=null){
                        shieldsWere.put(block, block.isToggled());
                        block.setToggled(false);
                    }
                    openShields.progress = i/(double)allBlocks.size();
                }
                openShields.finish();
                calcStep++;
                return true;
            case 2://build groups
                buildChamberGroups(allBlocks, buildGroups);
                calcStep++;
                return true;
            case 3://propogate neutron flux
                Queue<Decal> fluxDecals = new Queue<>();
                for(int i = 0; i<chamberGroups.size(); i++){
                    ChamberGroup group = chamberGroups.get(i);
                    propogateNeutronFlux(group, false, fluxDecals, true);
                    propogateFlux.progress = i/(double)chamberGroups.size();
                }
                for(Block block : blocks){
                    if(block.template.fuelChamber!=null)fluxDecals.enqueue(new CellFluxDecal(block.pos, block.chamberGroup==null?block.neutronFlux:block.chamberGroup.neutronFlux, block.chamberGroup==null?(block.fuel==null?0:block.fuel.stats.criticality):block.chamberGroup.criticality));
                }
                if(addDecals)for(Decal d : fluxDecals)decals.enqueue(d);
                propogateFlux.finish();
                calcStep++;
                return true;
            case 4://repropogate neutron flux
                calcSubstep++;
                rePropogateFlux.name = "Re-propogating Neutron Flux"+(calcSubstep>1?" ("+calcSubstep+")":"");
                int lastActive = 0;
                for(ChamberGroup group : chamberGroups){
                    boolean wasActive = group.isActive();
                    group.hadFlux = group.neutronFlux;
                    HashMap<Block, Block> sources = new HashMap<>();
                    HashMap<Block, Float> sourceEffs = new HashMap<>();
                    for(Block b : group.blocks){
                        sources.put(b, b.source);
                        sourceEffs.put(b, b.sourceEfficiency);
                    }
                    group.clearData();
                    for(Block b : sources.keySet()){
                        b.source = sources.get(b);
                        b.sourceEfficiency = sourceEffs.get(b);
                    }
                    if(wasActive)lastActive += group.size();
                    group.wasActive = wasActive;
                }
                fluxDecals = new Queue<>();
                for(int i = 0; i<chamberGroups.size(); i++){
                    ChamberGroup group = chamberGroups.get(i);
                    propogateNeutronFlux(group, false, fluxDecals, false);
                    rePropogateFlux.progress = i/(double)chamberGroups.size();
                }
                for(Block block : blocks){
                    if(block.template.fuelChamber!=null)fluxDecals.enqueue(new CellFluxDecal(block.pos, block.chamberGroup==null?block.neutronFlux:block.chamberGroup.neutronFlux, block.chamberGroup==null?(block.fuel==null?0:block.fuel.stats.criticality):block.chamberGroup.criticality));
                }
                if(addDecals)for(Decal d : fluxDecals)decals.enqueue(d);
                int nowActive = 0;
                for(ChamberGroup group : chamberGroups){
                    if(group.isActive())nowActive += group.size();
                    if(!group.wasActive){
                        group.neutronFlux = group.hadFlux;
                    }
                }
                if(nowActive!=lastActive)return true;
                rePropogateFlux.finish();
                calcSubstep = 0;
                calcStep++;
                return true;
            case 5://post flux calc
                for(int i = 0; i<blocks.size(); i++){
                    Block block = blocks.get(i);
                    if(block.isFuelChamber())postFluxCalc(block, addDecals);
                    postFluxCalc.progress = i/(double)blocks.size();
                }
                postFluxCalc.finish();
                calcStep++;
                return true;
            case 6://coolers
                calcSubstep++;
                boolean somethingChanged = false;
                calcCoolers.name = "Calculating Coolers"+(calcSubstep>1?" ("+calcSubstep+")":"");
                for(int i = 0; i<blocks.size(); i++){
                    if(calculateCooler(blocks.get(i), addDecals))somethingChanged = true;
                    calcCoolers.progress = i/(double)blocks.size();
                }
                if(somethingChanged)return true;
                calcCoolers.finish();
                calcSubstep = 0;
                calcStep++;
                return true;
            case 7://init chambers
                initChambersStep(addDecals, initChambers);
                calcStep++;
                return true;
            case 8://build clusters
                buildClustersStep(allBlocks, buildClusters);
                calcStep++;
                return true;
            case 9://calculate clusters
                calcClustersStep(calcClusters);
                calcStep++;
                return true;
            case 10://calculate stats
                calcOutputStats(allBlocks, false, calcStats);
                calcStep++;
                return true;
            //</editor-fold>
            //<editor-fold defaultstate="collapsed" desc="Shutdown Factor">
            case 11://clear data & calculate casing
                chamberGroupsWereActive.clear();
                for(ChamberGroup group : chamberGroups)if(group.isActive())chamberGroupsWereActive.add(group);
                clearData(allBlocks);
                validate();
                calcCasingStep(addDecals);
                shutdownCalcCasing.finish();
                calcStep++;
                return true;
            case 12://close shields
                for(int i = 0; i<allBlocks.size(); i++){
                    Block block = allBlocks.get(i);
                    if(block.template.neutronShield!=null)block.setToggled(true);
                    shutdownCloseShields.progress = i/(double)allBlocks.size();
                }
                shutdownCloseShields.finish();
                calcStep++;
                return true;
            case 13://build groups
                buildChamberGroups(allBlocks, shutdownBuildGroups);
                calcStep++;
                return true;
            case 14://propogate neutron flux
                fluxDecals = new Queue<>();
                for(int i = 0; i<chamberGroups.size(); i++){
                    ChamberGroup group = chamberGroups.get(i);
                    propogateNeutronFlux(group, chamberGroupsWereActive.contains(group), fluxDecals, true);
                    shutdownPropogateFlux.progress = i/(double)chamberGroups.size();
                }
                for(Block block : allBlocks){
                    if(block.template.fuelChamber!=null)fluxDecals.enqueue(new CellFluxDecal(block.pos, block.chamberGroup==null?block.neutronFlux:block.chamberGroup.neutronFlux, block.chamberGroup==null?(block.fuel==null?0:block.fuel.stats.criticality):block.chamberGroup.criticality));
                }
                if(addDecals)for(Decal d : fluxDecals)decals.enqueue(d);
                shutdownPropogateFlux.finish();
                calcStep++;
                return true;
            case 15://repropogate neutron flux
                calcSubstep++;
                shutdownRePropogateFlux.name = "Re-propogating Neutron Flux"+(calcSubstep>1?" ("+calcSubstep+")":"");
                lastActive = 0;
                for(ChamberGroup group : chamberGroups){
                    boolean wasActive = group.isActive();
                    group.hadFlux = group.neutronFlux;
                    HashMap<Block, Block> sources = new HashMap<>();
                    HashMap<Block, Float> sourceEffs = new HashMap<>();
                    for(Block b : group.blocks){
                        sources.put(b, b.source);
                        sourceEffs.put(b, b.sourceEfficiency);
                    }
                    group.clearData();
                    for(Block b : sources.keySet()){
                        b.source = sources.get(b);
                        b.sourceEfficiency = sourceEffs.get(b);
                    }
                    if(wasActive)lastActive += group.size();
                    group.wasActive = wasActive;
                }
                fluxDecals = new Queue<>();
                for(int i = 0; i<chamberGroups.size(); i++){
                    ChamberGroup group = chamberGroups.get(i);
                    propogateNeutronFlux(group, chamberGroupsWereActive.contains(group), fluxDecals, false);
                    shutdownRePropogateFlux.progress = i/(double)chamberGroups.size();
                }
                for(Block block : allBlocks){
                    if(block.template.fuelChamber!=null)fluxDecals.enqueue(new CellFluxDecal(block.pos, block.chamberGroup==null?block.neutronFlux:block.chamberGroup.neutronFlux, block.chamberGroup==null?(block.fuel==null?0:block.fuel.stats.criticality):block.chamberGroup.criticality));
                }
                for(Decal d : fluxDecals)shutdownFluxDecals.enqueue(d);
                if(addDecals)for(Decal d : fluxDecals)decals.enqueue(d);
                nowActive = 0;
                for(ChamberGroup group : chamberGroups){
                    if(group.isActive())nowActive += group.size();
                    if(!group.wasActive){
                        group.neutronFlux = group.hadFlux;
                    }
                }
                if(nowActive!=lastActive)return true;
                shutdownRePropogateFlux.finish();
                calcSubstep = 0;
                calcStep++;
                return true;
            case 16://post flux calc
                for(int i = 0; i<allBlocks.size(); i++){
                    Block block = allBlocks.get(i);
                    if(block.isFuelChamber())postFluxCalc(block, addDecals);
                    shutdownPostFluxCalc.progress = i/(double)allBlocks.size();
                }
                shutdownPostFluxCalc.finish();
                calcStep++;
                return true;
            case 17://coolers
                calcSubstep++;
                somethingChanged = false;
                shutdownCalcCoolers.name = "Calculating Coolers"+(calcSubstep>1?" ("+calcSubstep+")":"");
                for(int i = 0; i<allBlocks.size(); i++){
                    if(calculateCooler(allBlocks.get(i), addDecals))somethingChanged = true;
                    shutdownCalcCoolers.progress = i/(double)allBlocks.size();
                }
                if(somethingChanged)return true;
                shutdownCalcCoolers.finish();
                calcSubstep = 0;
                calcStep++;
                return true;
            case 18://init chambers
                initChambersStep(addDecals, shutdownInitChambers);
                calcStep++;
                return true;
            case 19://build clusters
                buildClustersStep(allBlocks, shutdownBuildClusters);
                calcStep++;
                return true;
            case 20://calculate clusters
                calcClustersStep(shutdownCalcClusters);
                calcStep++;
                return true;
            case 21://calculate stats
                calcOutputStats(allBlocks, false, shutdownCalcStats);
                calcShutdown.finish();
                offOutput = totalTotalOutput;
                calcStep++;
                return true;
            //</editor-fold>
            //<editor-fold defaultstate="collapsed" desc="Partial Shutdown">
            case 22://clear data & calculate casing
                clearData(allBlocks);
                validate();
                calcCasingStep(addDecals);
                partialShutdownCalcCasing.finish();
                calcStep++;
                return true;
            case 23://reset shields
                for(Block b : shieldsWere.keySet()){
                    b.setToggled(shieldsWere.get(b));
                }
                partialShutdownResetShields.finish();
                calcStep++;
                return true;
            case 24://build groups
                buildChamberGroups(allBlocks, partialShutdownBuildGroups);
                calcStep++;
                return true;
            case 25://propogate neutron flux
                fluxDecals = new Queue<>();
                for(int i = 0; i<chamberGroups.size(); i++){
                    ChamberGroup group = chamberGroups.get(i);
                    propogateNeutronFlux(group, chamberGroupsWereActive.contains(group), fluxDecals, true);
                    partialShutdownPropogateFlux.progress = i/(double)chamberGroups.size();
                }
                for(Block block : allBlocks){
                    if(block.template.fuelChamber!=null)fluxDecals.enqueue(new CellFluxDecal(block.pos, block.chamberGroup==null?block.neutronFlux:block.chamberGroup.neutronFlux, block.chamberGroup==null?(block.fuel==null?0:block.fuel.stats.criticality):block.chamberGroup.criticality));
                }
                for(Decal d : fluxDecals)initialFluxDecals.enqueue(d);
                if(addDecals)for(Decal d : fluxDecals)decals.enqueue(d);
                partialShutdownPropogateFlux.finish();
                calcStep++;
                return true;
            case 26://repropogate neutron flux
                calcSubstep++;
                partialShutdownRePropogateFlux.name = "Re-propogating Neutron Flux"+(calcSubstep>1?" ("+calcSubstep+")":"");
                lastActive = 0;
                for(ChamberGroup group : chamberGroups){
                    boolean wasActive = group.isActive();
                    group.hadFlux = group.neutronFlux;
                    HashMap<Block, Block> sources = new HashMap<>();
                    HashMap<Block, Float> sourceEffs = new HashMap<>();
                    for(Block b : group.blocks){
                        sources.put(b, b.source);
                        sourceEffs.put(b, b.sourceEfficiency);
                    }
                    group.clearData();
                    for(Block b : sources.keySet()){
                        b.source = sources.get(b);
                        b.sourceEfficiency = sourceEffs.get(b);
                    }
                    if(wasActive)lastActive += group.size();
                    group.wasActive = wasActive;
                }
                fluxDecals = new Queue<>();
                for(int i = 0; i<chamberGroups.size(); i++){
                    ChamberGroup group = chamberGroups.get(i);
                    propogateNeutronFlux(group, chamberGroupsWereActive.contains(group), fluxDecals, false);
                    partialShutdownRePropogateFlux.progress = i/(double)chamberGroups.size();
                }
                for(Block block : allBlocks){
                    if(block.template.fuelChamber!=null)fluxDecals.enqueue(new CellFluxDecal(block.pos, block.chamberGroup==null?block.neutronFlux:block.chamberGroup.neutronFlux, block.chamberGroup==null?(block.fuel==null?0:block.fuel.stats.criticality):block.chamberGroup.criticality));
                }
                for(Decal d : fluxDecals)finalFluxDecals.enqueue(d);
                if(addDecals)for(Decal d : fluxDecals)decals.enqueue(d);
                nowActive = 0;
                for(ChamberGroup group : chamberGroups){
                    if(group.isActive())nowActive += group.size();
                    if(!group.wasActive){
                        group.neutronFlux = group.hadFlux;
                    }
                }
                if(nowActive!=lastActive)return true;
                partialShutdownRePropogateFlux.finish();
                calcSubstep = 0;
                calcStep++;
                return true;
            case 27://post flux calc
                for(int i = 0; i<allBlocks.size(); i++){
                    Block block = allBlocks.get(i);
                    if(block.isFuelChamber())postFluxCalc(block, addDecals);
                    partialShutdownPostFluxCalc.progress = i/(double)allBlocks.size();
                }
                partialShutdownPostFluxCalc.finish();
                calcStep++;
                return true;
            case 28://coolers
                calcSubstep++;
                somethingChanged = false;
                partialShutdownCalcCoolers.name = "Calculating Coolers"+(calcSubstep>1?" ("+calcSubstep+")":"");
                for(int i = 0; i<allBlocks.size(); i++){
                    if(calculateCooler(allBlocks.get(i), addDecals))somethingChanged = true;
                    partialShutdownCalcCoolers.progress = i/(double)allBlocks.size();
                }
                if(somethingChanged)return true;
                partialShutdownCalcCoolers.finish();
                calcSubstep = 0;
                calcStep++;
                return true;
            case 29://init chambers
                initChambersStep(addDecals, partialShutdownInitChambers);
                calcStep++;
                return true;
            case 30://build clusters
                buildClustersStep(allBlocks, partialShutdownBuildClusters);
                calcStep++;
                return true;
            case 31://calculate clusters
                calcClustersStep(partialShutdownCalcClusters);
                calcStep++;
                return true;
            case 32://calculate stats
                calcOutputStats(allBlocks, true, partialShutdownCalcStats);
                calcPartialShutdown.finish();
                shutdownFactor = totalTotalOutput==0?0:(1-(offOutput/totalTotalOutput));
                calcStep = 0;
                return false;
            //</editor-fold>
            default:
                throw new IllegalStateException("Invalid calculation step: "+calcStep+"!");
        }
    }
    public void propogateNeutronFlux(ChamberGroup group, boolean force, Queue<Decal> fluxDecals, boolean initialPropogation){
        if(!initialPropogation&&!group.wasActive)return;
        for(Block b : group.blocks){
            propogateNeutronFlux(b, force, fluxDecals, initialPropogation);
        }
    }
    public void propogateNeutronFlux(Block that, boolean force, Queue<Decal> fluxDecals, boolean initialPropogation){
        if(!that.isFuelChamber())return;
        if(that.fuel==null)return;
        if(!force&&!that.chamberGroup.isPrimed()&&that.chamberGroup.neutronFlux<that.chamberGroup.criticality)return;
        if(that.hasPropogated)return;
        that.hasPropogated = true;
        int intrinsicFlux = that.fuel.stats.intrinsicFlux;
        float intrinsicEff = getSpecificConfiguration().settings.intrinsicFluxEfficiency;
        int neutronReach = getSpecificConfiguration().settings.neutronReach;
        for(Direction d : Direction.values()){
            int flux = intrinsicFlux;
            int length = 0;
            float efficiency = 0;
            for(int i = 1; i<=neutronReach+1; i++){
                if(!contains(that.pos.offset(d, i)))break;
                Block block = getBlock(that.pos.offset(d, i));
                if(block==null)break;
                if(block.isModerator()){
                    flux += block.template.moderator.flux;
                    efficiency += block.template.moderator.efficiency;
                    length++;
                    continue;
                }
                if(block.isShield()){
                    efficiency += block.template.neutronShield.efficiency;
                    length++;
                    continue;
                }
                // Gas coolers block neutron lines in NC PBR
                if(block.isFuelChamber()){
                    if(block.fuel==null)break;
                    if(length==0){
                        if(intrinsicFlux<=0)break;
                        block.chamberGroup.neutronFlux += intrinsicFlux;
                        block.heatMult++;
                        block.lineEfficiencyCount++;
                        block.lineEfficiencySum += intrinsicEff;
                        fluxDecals.enqueue(new AdjacentModeratorLineDecal(that.pos, d, intrinsicEff));
                        propogateNeutronFlux(block.chamberGroup, false, fluxDecals, initialPropogation);
                        break;
                    }
                    block.chamberGroup.neutronFlux += flux;
                    block.heatMult++;
                    block.lineEfficiencyCount++;
                    if(flux>0)block.lineEfficiencySum += efficiency/length;
                    int f = intrinsicFlux;
                    for(int j = 1; j<i; j++){
                        Block b = getBlock(that.pos.offset(d, j));
                        if(b.isModerator())f += b.template.moderator.flux;
                        fluxDecals.enqueue(new OverhaulModeratorLineDecal(that.pos.offset(d, j), d, f, efficiency/length));
                    }
                    fluxDecals.enqueue(new AdjacentModeratorLineDecal(that.pos, d, efficiency/length));
                    propogateNeutronFlux(block.chamberGroup, false, fluxDecals, initialPropogation);
                    break;
                }
                if(block.isReflector()){
                    if(length==0)break;
                    if(length>neutronReach/2)break;
                    that.chamberGroup.neutronFlux += (int)Math.floor(2.0*flux*block.template.reflector.reflectivity);
                    that.heatMult++;
                    that.lineEfficiencyCount++;
                    if(flux>0)that.lineEfficiencySum += (efficiency/length)*block.template.reflector.efficiency;
                    int f = intrinsicFlux;
                    for(int j = 1; j<i; j++){
                        Block b = getBlock(that.pos.offset(d, j));
                        if(b.isModerator())f += b.template.moderator.flux;
                        fluxDecals.enqueue(new OverhaulModeratorLineDecal(that.pos.offset(d, j), d, f, efficiency/length));
                    }
                    f = 0;
                    for(int j = i-1; j>=1; j--){
                        Block b = getBlock(that.pos.offset(d, j));
                        if(b.isModerator())f += b.template.moderator.flux*block.template.reflector.reflectivity;
                        fluxDecals.enqueue(new OverhaulModeratorLineDecal(that.pos.offset(d, j), d.getOpposite(), (int)(flux*block.template.reflector.reflectivity)+f, efficiency/length));
                    }
                    fluxDecals.enqueue(new AdjacentModeratorLineDecal(that.pos, d, efficiency/length));
                    fluxDecals.enqueue(new ReflectorAdjacentModeratorLineDecal(block.pos, d.getOpposite()));
                    break;
                }
                if(block.isIrradiator()){
                    if(block.irradiatorRecipe==null)break;
                    if(length==0){
                        if(intrinsicFlux<=0)break;
                        that.heatMult++;
                        that.lineEfficiencyCount++;
                        that.lineEfficiencySum += intrinsicEff*block.irradiatorRecipe.stats.efficiency;
                        fluxDecals.enqueue(new AdjacentModeratorLineDecal(that.pos, d, intrinsicEff));
                        fluxDecals.enqueue(new IrradiatorAdjacentModeratorLineDecal(block.pos, d.getOpposite()));
                        break;
                    }
                    that.heatMult++;
                    that.lineEfficiencyCount++;
                    if(flux>0)that.lineEfficiencySum += (efficiency/length)*block.irradiatorRecipe.stats.efficiency;
                    int f = intrinsicFlux;
                    for(int j = 1; j<i; j++){
                        Block b = getBlock(that.pos.offset(d, j));
                        if(b.isModerator())f += b.template.moderator.flux;
                        fluxDecals.enqueue(new OverhaulModeratorLineDecal(that.pos.offset(d, j), d, f, efficiency/length));
                    }
                    fluxDecals.enqueue(new AdjacentModeratorLineDecal(that.pos, d, efficiency/length));
                    fluxDecals.enqueue(new IrradiatorAdjacentModeratorLineDecal(block.pos, d.getOpposite()));
                    break;
                }
                break;
            }
        }
    }
    public void postFluxCalc(Block that, boolean addDecals){
        if(!that.isFuelChamberActive())return;
        if(that.fuel==null)return;
        int intrinsicFlux = that.fuel.stats.intrinsicFlux;
        int neutronReach = getSpecificConfiguration().settings.neutronReach;
        for(Direction d : Direction.values()){
            int flux = intrinsicFlux;
            int length = 0;
            HashMap<Block, Integer> shieldFluxes = new HashMap<>();
            Queue<Block> toActivate = new Queue<>();
            Queue<Block> toValidate = new Queue<>();
            for(int i = 1; i<=neutronReach+1; i++){
                if(!contains(that.pos.offset(d, i)))break;
                Block block = getBlock(that.pos.offset(d, i));
                if(block==null)break;
                boolean skip = false;
                if(block.isModerator()){
                    length++;
                    flux += block.template.moderator.flux;
                    if(i==1)toActivate.enqueue(block);
                    toValidate.enqueue(block);
                    skip = true;
                }
                if(block.isShield()){
                    length++;
                    if(i==1)toActivate.enqueue(block);
                    toValidate.enqueue(block);
                    block.shieldActive = true;
                    if(addDecals)decals.enqueue(new BlockValidDecal(block.pos));
                    shieldFluxes.put(block, flux);
                    skip = true;
                }
                if(skip)continue;
                if(block.isFuelChamberActive()){
                    if(block.fuel==null)break;
                    if(length==0)break;
                    for(Block b : shieldFluxes.keySet()){
                        b.neutronFlux += shieldFluxes.get(b);
                    }
                    for(Block b : toActivate){
                        b.moderatorActive = true;
                        if(addDecals){
                            decals.enqueue(new ModeratorActiveDecal(b.pos, d.getOpposite()));
                        }
                    }
                    for(Block b : toValidate){
                        b.moderatorValid = true;
                        if(addDecals)decals.enqueue(new BlockValidDecal(b.pos));
                    }
                    break;
                }
                if(block.isReflector()){
                    if(length==0)break;
                    if(length>neutronReach/2)break;
                    block.reflectorActive = true;
                    if(addDecals)decals.enqueue(new BlockValidDecal(block.pos));
                    for(Block b : shieldFluxes.keySet()){
                        b.neutronFlux += (int)Math.floor(flux*(1.0+block.template.reflector.reflectivity));
                    }
                    for(Block b : toActivate){
                        b.moderatorActive = true;
                        if(addDecals){
                            decals.enqueue(new ModeratorActiveDecal(b.pos, d.getOpposite()));
                        }
                    }
                    for(Block b : toValidate){
                        b.moderatorValid = true;
                        if(addDecals)decals.enqueue(new BlockValidDecal(b.pos));
                    }
                    break;
                }
                if(block.isIrradiator()){
                    if(block.irradiatorRecipe==null)break;
                    if(length==0){
                        if(intrinsicFlux<=0)break;
                        block.neutronFlux += intrinsicFlux;
                        if(addDecals)decals.enqueue(new BlockValidDecal(block.pos));
                        break;
                    }
                    for(Block b : shieldFluxes.keySet()){
                        b.neutronFlux += shieldFluxes.get(b);
                    }
                    block.neutronFlux += flux;
                    if(addDecals)decals.enqueue(new BlockValidDecal(block.pos));
                    for(Block b : toActivate){
                        b.moderatorActive = true;
                        if(addDecals){
                            decals.enqueue(new ModeratorActiveDecal(b.pos, d.getOpposite()));
                        }
                    }
                    for(Block b : toValidate){
                        b.moderatorValid = true;
                        if(addDecals)decals.enqueue(new BlockValidDecal(b.pos));
                    }
                    break;
                }
                break;
            }
        }
        that.hasPropogated = true;
    }
    /**
     * Calculates the gas cooler
     *
     * @param block the block
     * @param addDecals whether or not to add decals
     * @return <code>true</code> if the cooler state has changed
     */
    public boolean calculateCooler(Block block, boolean addDecals){
        if(!block.isCooler())return false;
        if(block.coolerRecipe==null)return false;
        boolean wasValid = block.coolerValid;
        for(NCPFPlacementRule rule : block.getRules()){
            if(!rule.isValid(block, this)){
                if(block.coolerValid&&addDecals)decals.enqueue(new BlockInvalidDecal(block.pos));
                block.coolerValid = false;
                return wasValid!=block.coolerValid;
            }
        }
        if(!block.coolerValid&&addDecals)decals.enqueue(new BlockValidDecal(block.pos));
        block.coolerValid = true;
        return wasValid!=block.coolerValid;
    }
    @Override
    public FormattedText getTooltip(boolean full){
        if(this.showDetails!=null)full = this.showDetails;
        synchronized(clusters){
            int validClusters = 0;
            for(Cluster c : clusters){
                if(c.isValid())validClusters++;
            }
            FormattedText text = new FormattedText();
            if(numControllers<1)text.addText("No controller!", Core.theme.getTooltipInvalidTextColor());
            if(numControllers>1)text.addText("Too many controllers!", Core.theme.getTooltipInvalidTextColor());
            if(missingCasings>0)text.addText("Casing incomplete! (Missing "+missingCasings+")", Core.theme.getTooltipInvalidTextColor());
            if(!missingInputPorts.isEmpty()){
                text.addText("Missing "+missingInputPorts.size()+" input port"+(missingInputPorts.size()==1?"":"s")+":", Core.theme.getTooltipInvalidTextColor());
                for(NCPFElement key : missingInputPorts.keySet()){
                    text.addText(" "+missingInputPorts.get(key).getDisplayName()+" - "+key.getDisplayName(), Core.theme.getTooltipInvalidTextColor());
                }
            }
            if(!missingOutputPorts.isEmpty()){
                text.addText("Missing "+missingOutputPorts.size()+" output port"+(missingOutputPorts.size()==1?"":"s")+":", Core.theme.getTooltipInvalidTextColor());
                for(NCPFElement key : missingOutputPorts.keySet()){
                    text.addText(" "+missingOutputPorts.get(key).getDisplayName()+" - "+key.getDisplayName(), Core.theme.getTooltipInvalidTextColor());
                }
            }
            text.addText("Total output: "+Math.round(totalTotalOutput*100)/100d+" mb/t\n"
                +"Total Heat: "+totalHeat+" H/t\n"
                +"Total Cooling: "+totalCooling+" H/t\n"
                +"Net Heat: "+netHeat+" H/t\n"
                +"Overall Efficiency: "+MathUtil.percent(totalEfficiency, 0)+"\n"
                +"Overall Heat Multiplier: "+MathUtil.percent(totalHeatMult, 0)+"\n"
                +"Sparsity Penalty Multiplier: "+Math.round(sparsityMult*10000)/10000d+"\n"
                +"Clusters: "+(validClusters==clusters.size()?clusters.size():(validClusters+"/"+clusters.size()))+"\n"
                +"Total Irradiation: "+totalIrradiation+"\n"
                +"Shutdown Factor: "+MathUtil.percent(shutdownFactor, 2), Core.theme.getTooltipTextColor());
            text.addText(getModuleTooltip()+"\n");
            for(BlockElement b : getSpecificConfiguration().blocks){
                if(b.port!=null)continue;
                String txt = "";
                for(Fuel f : b.fuels){
                    int i = getRecipeCount(f);
                    if(i>0){
                        txt += "\n"+f.getDisplayName()+": "+i;
                    }
                }
                for(IrradiatorRecipe r : b.irradiatorRecipes){
                    int i = getRecipeCount(r);
                    if(i>0){
                        txt += "\n"+r.getDisplayName()+": "+i;
                    }
                }
                for(CoolerRecipe r : b.coolerRecipes){
                    int i = getRecipeCount(r);
                    if(i>0){
                        txt += "\n"+r.getDisplayName()+": "+i;
                    }
                }
                if(!txt.isEmpty())text.addText(txt);
            }
            if(full){
                HashMap<String, Integer> counts = new HashMap<>();
                HashMap<String, Color> colors = new HashMap<>();
                ArrayList<String> order = new ArrayList<>();
                for(Cluster c : clusters){
                    String str = c.getTooltip();
                    if(counts.containsKey(str)){
                        counts.put(str, counts.get(str)+1);
                    }else{
                        counts.put(str, 1);
                        order.add(str);
                    }
                    if(!c.isCreated()){
                        colors.put(str, Core.theme.getClusterInvalidColor());
                    }else if(!c.isConnectedToWall){
                        colors.put(str, Core.theme.getClusterDisconnectedColor());
                    }else if(c.netHeat>0)colors.put(str, Core.theme.getClusterOverheatingColor());
                    else if(c.coolingPenaltyMult!=1)colors.put(str, Core.theme.getClusterOvercoolingColor());
                }
                for(String str : order){
                    int count = counts.get(str);
                    String s;
                    if(count==1)s = "\n\n"+str;
                    else{
                        s = "\n\n"+count+" similar clusters:\n\n"+str;
                    }
                    text.addText(s, colors.get(str));
                }
            }
            return text;
        }
    }
    @Override
    public boolean validate(){
        return false;
    }
    public Cluster getCluster(Block block){
        if(block==null)return null;
        if(!block.canCluster())return null;
        synchronized(clusters){
            for(Cluster cluster : clusters){
                if(cluster.contains(block))return cluster;
            }
        }
        return new Cluster(block);
    }
    public ChamberGroup getChamberGroup(Block block){
        if(block==null)return null;
        if(!block.isFuelChamber())return null;
        for(ChamberGroup group : chamberGroups){
            if(group.contains(block))return group;
        }
        return new ChamberGroup(block);
    }
    public int getRecipeCount(NCPFElement recipe){
        int count = 0;
        for(Block block : getBlocks()){
            if(block.template.parent!=null)continue;
            if(block.getRecipe()==recipe)count++;
        }
        return count;
    }
    public HashMap<NCPFElement, Integer> getRecipeCounts(){
        HashMap<NCPFElement, Integer> counts = new HashMap<>();
        for(Block block : getBlocks()){
            if(block.template.parent!=null)continue;
            NCPFElement recipe = block.getRecipe();
            if(recipe==null)continue;
            if(counts.containsKey(recipe))counts.put(recipe, counts.get(recipe)+1);
            else
                counts.put(recipe, 1);
        }
        return counts;
    }
    public class Cluster{
        public ArrayList<Block> blocks = new ArrayList<>();
        public boolean isConnectedToWall = false;
        public float efficiency;
        public int totalHeat, totalCooling, netHeat;
        public double baseHeat, effectiveHeat;
        public float heatMult, coolingPenaltyMult;
        public int irradiation;
        public Cluster(Block block){
            blocks.addAll(toList(getClusterBlocks(block, false)));
            isConnectedToWall = wallCheck(blocks);
            if(!isConnectedToWall){
                isConnectedToWall = wallCheck(toList(getClusterBlocks(block, true)));
            }
            for(Block b : blocks){
                b.cluster = this;
            }
        }
        private Cluster(){
        }
        private boolean isValid(){
            return isConnectedToWall&&isCreated();
        }
        public boolean isCreated(){
            for(Block block : blocks){
                if(block.template.createsCluster())return true;
            }
            return false;
        }
        public boolean contains(Block block){
            return blocks.contains(block);
        }
        public boolean contains(BlockPos pos){
            for(Block b : blocks){
                if(b.pos.equals(pos))return true;
            }
            return false;
        }
        private boolean wallCheck(ArrayList<Block> blocks){
            for(Block block : blocks){
                if(block.pos.x==1||block.pos.y==1||block.pos.z==1)return true;
                if(block.pos.x==getInternalWidth()||block.pos.y==getInternalHeight()||block.pos.z==getInternalDepth())return true;
            }
            return false;
        }
        public String getTooltip(){
            if(!isCreated())return "Invalid cluster!";
            if(!isValid())return "Cluster is not connected to the casing!";
            return "Efficiency: "+MathUtil.percent(efficiency, 0)+"\n"
                +"Total Heating: "+totalHeat+" H/t\n"
                +"Total Cooling: "+totalCooling+" H/t\n"
                +"Net Heating: "+netHeat+" H/t\n"
                +"Heat Multiplier: "+MathUtil.percent(heatMult, 0)+"\n"
                +"Cooling penalty mult: "+Math.round(coolingPenaltyMult*10000)/10000d;
        }
        private Cluster copy(OverhaulPBR newPBR){
            Cluster copy = new Cluster();
            for(Block b : blocks){
                copy.blocks.add(newPBR.getBlock(b.pos));
            }
            copy.isConnectedToWall = isConnectedToWall;
            copy.efficiency = efficiency;
            copy.totalHeat = totalHeat;
            copy.totalCooling = totalCooling;
            copy.netHeat = netHeat;
            copy.baseHeat = baseHeat;
            copy.effectiveHeat = effectiveHeat;
            copy.heatMult = heatMult;
            copy.coolingPenaltyMult = coolingPenaltyMult;
            copy.irradiation = irradiation;
            return copy;
        }
    }
    public class ChamberGroup{
        public ArrayList<Block> blocks = new ArrayList<>();
        public int criticality = 0;
        public int neutronFlux = 0;
        public int hadFlux;
        public boolean wasActive;
        public int openFaces = -1;
        public ChamberGroup(Block block){
            blocks.addAll(toList(getBlocks(block)));
            int fuelCriticality = 0;
            for(Block b : blocks){
                b.chamberGroup = this;
                if(b.fuel==null)continue;
                fuelCriticality = b.fuel.stats.criticality;
            }
            criticality = fuelCriticality*getSurfaceFactor();
        }
        private ChamberGroup(){
        }
        public boolean contains(Block block){
            return blocks.contains(block);
        }
        private HashMap<Integer, ArrayList<Block>> getBlocks(Block start){
            HashMap<Integer, ArrayList<Block>> results = new HashMap<>();
            ArrayList<Block> zero = new ArrayList<>();
            if(start.isFuelChamber()){
                zero.add(start);
            }
            results.put(0, zero);
            int maxDistance = getInternalVolume();
            for(int i = 0; i<maxDistance; i++){
                ArrayList<Block> layer = new ArrayList<>();
                ArrayList<Block> lastLayer = new ArrayList<>(results.get(i));
                if(i==0&&lastLayer.isEmpty()){
                    lastLayer.add(start);
                }
                for(Block block : lastLayer){
                    FOR:
                    for(Direction d : Direction.values()){
                        if(!OverhaulPBR.this.contains(block.pos.offset(d)))continue;
                        Block newBlock = getBlock(block.pos.offset(d));
                        if(newBlock==null)continue;
                        if(!newBlock.isEqual(start))continue;
                        if(!newBlock.isFuelChamber()||newBlock.fuel!=start.fuel){
                            continue;
                        }
                        for(Block oldbl : lastLayer){
                            if(oldbl==newBlock){
                                continue FOR;
                            }
                        }
                        if(i>0){
                            for(Block oldbl : results.get(i-1)){
                                if(oldbl==newBlock){
                                    continue FOR;
                                }
                            }
                        }
                        for(Block oldbl : layer){
                            if(oldbl==newBlock){
                                continue FOR;
                            }
                        }
                        layer.add(newBlock);
                    }
                }
                if(layer.isEmpty())break;
                results.put(i+1, layer);
            }
            return results;
        }
        public int size(){
            return blocks.size();
        }
        public int getOpenFaces(){
            if(openFaces==-1){
                int open = 0;
                for(Block b1 : blocks){
                    DIRECTION:
                    for(Direction d : Direction.values()){
                        BlockPos pos = b1.pos.offset(d);
                        for(Block b2 : blocks){
                            if(b2.pos.equals(pos))continue DIRECTION;
                        }
                        open++;
                    }
                }
                openFaces = open;
            }
            return openFaces;
        }
        public int getBunchingFactor(){
            return 6*size()/getOpenFaces();
        }
        public int getSurfaceFactor(){
            return getOpenFaces()/6;
        }
        public int getTotalHeatMult(){
            int total = 0;
            for(Block b : blocks)total += b.heatMult;
            return total;
        }
        public boolean isActive(){
            return neutronFlux>=criticality&&!blocks.isEmpty()&&blocks.get(0).fuel!=null;
        }
        private void clearData(){
            for(Block b : blocks)b.clearData();
            openFaces = -1;
            wasActive = false;
            neutronFlux = 0;
        }
        public int getRequiredSources(){
            return getSurfaceFactor();
        }
        public int getSources(){
            int sources = 0;
            for(Block b : blocks){
                if(b.isPrimed())sources++;
            }
            return sources;
        }
        public boolean isPrimed(){
            for(Block b : blocks){
                if(b.fuel!=null&&b.fuel.stats.selfPriming)return true;
            }
            return getSources()>=getRequiredSources();
        }
    }
    @Override
    public synchronized void clearData(List<Block> blocks){
        super.clearData(blocks);
        synchronized(clusters){
            clusters.clear();
        }
        totalOutput.clear();
        totalBaseHeat = totalEffectiveHeat = 0;
        shutdownFactor = totalTotalOutput = totalEfficiency = totalHeatMult = sparsityMult = totalFuelChambers = totalCooling = totalHeat = netHeat = totalIrradiation = functionalBlocks = 0;
    }
    private HashMap<Integer, ArrayList<Block>> getClusterBlocks(Block start, boolean useConductors){
        HashMap<Integer, ArrayList<Block>> results = new HashMap<>();
        ArrayList<Block> zero = new ArrayList<>();
        if(start.canCluster()||(useConductors&&start.isConductor())){
            zero.add(start);
        }
        results.put(0, zero);
        int maxDistance = getInternalVolume();
        for(int i = 0; i<maxDistance; i++){
            ArrayList<Block> layer = new ArrayList<>();
            ArrayList<Block> lastLayer = new ArrayList<>(results.get(i));
            if(i==0&&lastLayer.isEmpty()){
                lastLayer.add(start);
            }
            for(Block block : lastLayer){
                FOR:
                for(Direction d : Direction.values()){
                    if(!contains(block.pos.offset(d)))continue;
                    Block newBlock = getBlock(block.pos.offset(d));
                    if(newBlock==null)continue;
                    if(!(newBlock.canCluster()||(useConductors&&newBlock.isConductor()))){
                        continue;
                    }
                    for(Block oldbl : lastLayer){
                        if(oldbl==newBlock){
                            continue FOR;
                        }
                    }
                    if(i>0){
                        for(Block oldbl : results.get(i-1)){
                            if(oldbl==newBlock){
                                continue FOR;
                            }
                        }
                    }
                    for(Block oldbl : layer){
                        if(oldbl==newBlock){
                            continue FOR;
                        }
                    }
                    layer.add(newBlock);
                }
            }
            if(layer.isEmpty())break;
            results.put(i+1, layer);
        }
        return results;
    }
    private static ArrayList<Block> toList(HashMap<Integer, ArrayList<Block>> blocks){
        ArrayList<Block> list = new ArrayList<>();
        for(int i : blocks.keySet()){
            list.addAll(blocks.get(i));
        }
        return list;
    }
    @Override
    public OverhaulPBR blankCopy(){
        return new OverhaulPBR(configuration, getInternalWidth(), getInternalHeight(), getInternalDepth());
    }
    @Override
    public synchronized OverhaulPBR doCopy(){
        OverhaulPBR copy = blankCopy();
        forEachPosition((pos) -> {
            copy.setBlock(pos, getBlock(pos));
        });
        synchronized(clusters){
            for(Cluster cluster : clusters){
                copy.clusters.add(cluster.copy(copy));
            }
        }
        copy.totalFuelChambers = totalFuelChambers;
        copy.totalCooling = totalCooling;
        copy.totalHeat = totalHeat;
        copy.netHeat = netHeat;
        copy.totalBaseHeat = totalBaseHeat;
        copy.totalEffectiveHeat = totalEffectiveHeat;
        copy.totalEfficiency = totalEfficiency;
        copy.totalHeatMult = totalHeatMult;
        copy.totalIrradiation = totalIrradiation;
        copy.functionalBlocks = functionalBlocks;
        copy.sparsityMult = sparsityMult;
        copy.totalOutput.addAll(totalOutput);
        copy.totalTotalOutput = totalTotalOutput;
        copy.shutdownFactor = shutdownFactor;
        return copy;
    }
    @Override
    public String getGeneralName(){
        return "Reactor";
    }
    @Override
    public boolean isCompatible(Multiblock<Block> other){
        return true;
    }
    @Override
    protected void getExtraParts(ArrayList<PartCount> parts){
    }
    @Override
    public String getDescriptionTooltip(){
        return "Overhaul PBRs are Pebble Bed Fission reactors in NuclearCraft: Overhauled";
    }
    @Override
    public void getSuggestors(ArrayList<Suggestor> suggestors){
        suggestors.add(new Suggestor<OverhaulPBR>("Fuel Chamber Suggestor", -1, -1){
            ArrayList<Priority> priorities = new ArrayList<>();
            {
                priorities.add(new Priority<OverhaulPBR>("Efficiency", true, true){
                    @Override
                    protected double doCompare(OverhaulPBR main, OverhaulPBR other){
                        return main.totalEfficiency-other.totalEfficiency;
                    }
                });
                priorities.add(new Priority<OverhaulPBR>("Output", true, true){
                    @Override
                    protected double doCompare(OverhaulPBR main, OverhaulPBR other){
                        return main.totalTotalOutput-other.totalTotalOutput;
                    }
                });
            }
            @Override
            public String getDescription(){
                return "Suggests adding Fuel chambers with moderators to increase efficiency and output";
            }
            @Override
            public void generateSuggestions(OverhaulPBR multiblock, Suggestor.SuggestionAcceptor suggestor){
                ArrayList<Block> baseChambers = new ArrayList<>();
                multiblock.getAvailableBlocks(baseChambers);
                for(Iterator<Block> it = baseChambers.iterator(); it.hasNext();){
                    Block b = it.next();
                    if(!b.isFuelChamber())it.remove();
                }
                ArrayList<Block> chambers = new ArrayList<>();
                for(Block baseChamber : baseChambers){
                    boolean hasPinned = false;
                    for(Fuel fuel : baseChamber.template.fuels){
                        if(Pinnable.isPinned(fuel)){
                            hasPinned = true;
                            break;
                        }
                    }
                    for(Fuel fuel : baseChamber.template.fuels){
                        if(hasPinned&&!Pinnable.isPinned(fuel))continue;
                        Block chamber = baseChamber.copy();
                        chamber.fuel = fuel;
                        chambers.add(chamber);
                    }
                }
                ArrayList<Block> moderators = new ArrayList<>();
                multiblock.getAvailableBlocks(moderators);
                for(Iterator<Block> it = moderators.iterator(); it.hasNext();){
                    Block b = it.next();
                    if(!b.isModerator())it.remove();
                }
                int[] chamberCount = new int[1];
                multiblock.forEachInternalPosition((pos) -> {
                    Block b = multiblock.getBlock(pos);
                    if(b!=null&&b.isFuelChamber()){
                        chamberCount[0]++;
                    }
                });
                suggestor.setCount((multiblock.getInternalVolume()-chamberCount[0])*chambers.size()*moderators.size());
                for(Block chamber : chambers){
                    for(Block moderator : moderators){
                        multiblock.forEachInternalPosition((pos) -> {
                            Block was = multiblock.getBlock(pos);
                            if(was!=null&&was.isFuelChamber())return;
                            ArrayList<Action> actions = new ArrayList<>();
                            Block ch = (Block)chamber.newInstance(pos);
                            ch.fuel = chamber.fuel;
                            actions.add(new SetblockAction(pos, ch));
                            SetblocksAction multi = new SetblocksAction(moderator);
                            for(Direction d : Direction.values()){
                                ArrayList<BlockPos> toSet = new ArrayList<>();
                                boolean yep = false;
                                for(int i = 1; i<=getSpecificConfiguration().settings.neutronReach+1; i++){
                                    BlockPos p = pos.offset(d, i);
                                    if(p.x==0||p.y==0||p.z==0||p.x==OverhaulPBR.this.x+1||p.y==OverhaulPBR.this.y+1||p.z==OverhaulPBR.this.z+1)break;
                                    if(!multiblock.contains(p))break;
                                    Block b = multiblock.getBlock(p);
                                    if(b!=null){
                                        if(b.isModerator())continue;
                                        if(b.isFuelChamber()){
                                            yep = true;
                                            break;
                                        }
                                    }
                                    if(i<=getSpecificConfiguration().settings.neutronReach){
                                        toSet.add(p);
                                    }
                                }
                                if(yep){
                                    for(BlockPos b : toSet)multi.add(b);
                                }
                            }
                            if(!multi.isEmpty())actions.add(multi);
                            if(suggestor.acceptingSuggestions())suggestor.suggest(new Suggestion("Add "+chamber.getName()+(multi.isEmpty()?"":" with "+moderator.getName()), actions, priorities, chamber.getTexture(), moderator.getTexture()));
                        });
                    }
                }
            }
        });
        suggestors.add(new Suggestor<OverhaulPBR>("Cooler Suggestor", -1, -1){
            ArrayList<Priority> priorities = new ArrayList<>();
            {
                priorities.add(new Priority<OverhaulPBR>("Temperature", true, true){
                    @Override
                    protected double doCompare(OverhaulPBR main, OverhaulPBR other){
                        return other.netHeat-main.netHeat;
                    }
                });
            }
            @Override
            public String getDescription(){
                return "Suggests adding or replacing gas coolers to cool the reactor";
            }
            @Override
            public void generateSuggestions(OverhaulPBR multiblock, Suggestor.SuggestionAcceptor suggestor){
                ArrayList<Block> coolers = new ArrayList<>();
                multiblock.getAvailableBlocks(coolers);
                for(Iterator<Block> it = coolers.iterator(); it.hasNext();){
                    Block block = it.next();
                    if(!block.isCooler()||block.template.coolerRecipes.isEmpty())it.remove();
                    else
                        block.coolerRecipe = block.template.coolerRecipes.get(0);
                }
                int[] count = new int[1];
                multiblock.forEachInternalPosition((pos) -> {
                    Block block = multiblock.getBlock(pos);
                    if(block==null||block.canBeQuickReplaced()){
                        count[0]++;
                    }
                });
                suggestor.setCount(count[0]*coolers.size());
                multiblock.forEachInternalPosition((pos) -> {
                    for(Block newBlock : coolers){
                        Block block = multiblock.getBlock(pos);
                        if(block==null||block.canBeQuickReplaced()){
                            int oldCooling = 0;
                            if(block!=null&&block.isCoolerActive())oldCooling = block.coolerRecipe.stats.cooling;
                            int newCooling = newBlock.coolerRecipe.stats.cooling;
                            if(newCooling>oldCooling&&multiblock.isValid(newBlock, pos))suggestor.suggest(new Suggestion(block==null?"Add "+newBlock.getName():"Replace "+block.getName()+" with "+newBlock.getName(), new SetblockAction(pos, newBlock.newInstance(pos)), priorities, newBlock.getTexture()));
                            else
                                suggestor.task.max--;
                        }
                    }
                });
            }
        });
    }
    @Override
    public boolean canBePlacedInCasingEdge(Block b){
        return b.isCasing()&&b.template.casing.edge;
    }
    @Override
    public boolean canBePlacedInCasingFace(Block b){
        return b.isCasing();
    }
    @Override
    public boolean canBePlacedWithinCasing(Block b){
        return !b.isCasing();
    }
    @Override
    public void buildDefaultCasing(){
        Block casing = null;
        Block window = null;
        Block controller = null;
        HashMap<NCPFElement, BlockElement> inPorts = new HashMap<>();
        HashMap<NCPFElement, BlockElement> outPorts = new HashMap<>();
        Block glassWindow = null;
        for(BlockElement template : getSpecificConfiguration().blocks){
            if(casing==null&&template.casing!=null&&template.casing.edge)casing = new Block(getConfiguration(), null, template);
            if(template.casing!=null&&!template.casing.edge&&template.controller==null&&template.port==null&&template.coolantVent==null&&template.neutronSource==null&&template.parent==null&&template.unToggled==null){
                String def = StringUtil.toLowerCase(template.definition.toString()+" "+template.getDisplayName());
                if(glassWindow==null&&(def.contains("glass")||def.contains("window"))){
                    glassWindow = new Block(getConfiguration(), null, template);
                }
                if(window==null)window = new Block(getConfiguration(), null, template);
            }
            if(controller==null&&template.controller!=null)controller = new Block(getConfiguration(), null, template);
        }
        if(glassWindow!=null)window = glassWindow;
        for(Block block : getBlocks(true)){
            if(block.template.recipePorts!=null&&block.getRecipe()!=null){
                inPorts.put(block.getRecipe(), block.template.recipePorts.input.block);
                outPorts.put(block.getRecipe(), block.template.recipePorts.output.block);
            }
        }
        final Block theCasing = casing;
        final Block theWindow = window==null?casing:window;
        final Block theController = controller;
        boolean[] hasPlacedTheController = new boolean[1];
        HashSet<NCPFElement> hasPlacedTheInputPort = new HashSet<>();
        HashSet<NCPFElement> hasPlacedTheOutputPort = new HashSet<>();
        for(Block block : getBlocks()){
            if(block.template.controller!=null)hasPlacedTheController[0] = true;
            if(block.template.parent!=null){
                if(block.isToggled()){
                    if(outPorts.containsKey(block.getRecipe()))hasPlacedTheOutputPort.add(block.getRecipe());
                }else{
                    if(inPorts.containsKey(block.getRecipe()))hasPlacedTheInputPort.add(block.getRecipe());
                }
            }
        }
        forEachCasingFacePosition((pos) -> {
            Block b = getBlock(pos);
            if(b!=null&&b.template.parent!=null&&!inPorts.containsKey(b.getRecipe())&&!outPorts.containsKey(b.getRecipe()))setBlock(pos, null);
        });
        forEachCasingFacePosition((pos) -> {
            if(getBlock(pos)!=null){
                if(getBlock(pos).template!=theCasing.template&&getBlock(pos).template!=theWindow.template)return;
            }
            if(!hasPlacedTheController[0]&&theController!=null){
                setBlock(pos, theController);
                hasPlacedTheController[0] = true;
                return;
            }
            for(Iterator<NCPFElement> it = inPorts.keySet().iterator(); it.hasNext();){
                NCPFElement recipe = it.next();
                if(hasPlacedTheInputPort.contains(recipe))continue;
                BlockElement template = inPorts.get(recipe);
                setBlock(pos, new Block(getConfiguration(), null, template));
                getBlock(pos).setRecipe(recipe);
                it.remove();
                return;
            }
            for(Iterator<NCPFElement> it = outPorts.keySet().iterator(); it.hasNext();){
                NCPFElement recipe = it.next();
                if(hasPlacedTheOutputPort.contains(recipe))continue;
                BlockElement template = outPorts.get(recipe);
                setBlock(pos, new Block(getConfiguration(), null, template));
                getBlock(pos).setRecipe(recipe);
                getBlock(pos).setToggled(true);
                it.remove();
                return;
            }
        });
        forEachCasingEdgePosition((pos) -> {
            if(getBlock(pos)!=null||theCasing==null)return;
            setBlock(pos, theCasing);
        });
        forEachCasingFacePosition((pos) -> {
            if(getBlock(pos)!=null||theWindow==null)return;
            setBlock(pos, theWindow);
        });
    }
    @Override
    public String getPreviewTexture(){
        return "multiblocks/overhaul_pbr";
    }
    @Override
    public LiteMultiblock<OverhaulPBR> compile(){
        return null;
    }
    @Override
    public OverhaulPBRDesign convertToDesign(){
        OverhaulPBRDesign design = new OverhaulPBRDesign(Core.project, x, y, z);
        forEachPosition((pos) -> {
            Block block = getBlock(pos);
            design.design[pos.x][pos.y][pos.z] = block==null?null:block.template;
            if(block!=null){
                design.fuels[pos.x][pos.y][pos.z] = block.fuel;
                design.irradiatorRecipes[pos.x][pos.y][pos.z] = block.irradiatorRecipe;
                design.coolerRecipes[pos.x][pos.y][pos.z] = block.coolerRecipe;
            }
        });
        return design;
    }
}
