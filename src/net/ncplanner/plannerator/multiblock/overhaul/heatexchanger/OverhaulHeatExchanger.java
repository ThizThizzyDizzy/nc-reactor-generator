package net.ncplanner.plannerator.multiblock.overhaul.heatexchanger;
import com.thizthizzydizzy.dizzyengine.graphics.image.Color;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.function.Consumer;
import net.ncplanner.plannerator.multiblock.Axis;
import net.ncplanner.plannerator.multiblock.BlockPos;
import net.ncplanner.plannerator.multiblock.CuboidalMultiblock;
import net.ncplanner.plannerator.multiblock.Direction;
import net.ncplanner.plannerator.multiblock.Multiblock;
import net.ncplanner.plannerator.multiblock.PartCount;
import net.ncplanner.plannerator.multiblock.editor.EditorSpace;
import net.ncplanner.plannerator.multiblock.editor.decal.BlockInvalidDecal;
import net.ncplanner.plannerator.multiblock.editor.decal.BlockValidDecal;
import net.ncplanner.plannerator.multiblock.editor.decal.MissingCasingDecal;
import net.ncplanner.plannerator.ncpf.NCPFConfigurationContainer;
import net.ncplanner.plannerator.ncpf.NCPFElement;
import net.ncplanner.plannerator.ncpf.NCPFElementStack;
import net.ncplanner.plannerator.planner.Core;
import net.ncplanner.plannerator.planner.FormattedText;
import net.ncplanner.plannerator.planner.MathUtil;
import net.ncplanner.plannerator.planner.Task;
import net.ncplanner.plannerator.planner.editor.suggestion.Suggestor;
import net.ncplanner.plannerator.planner.gui.Component;
import net.ncplanner.plannerator.planner.gui.menu.MenuEdit;
import net.ncplanner.plannerator.planner.gui.menu.component.editor.MenuComponentEditorGrid;
import net.ncplanner.plannerator.planner.module.OverhaulModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
import net.ncplanner.plannerator.planner.ncpf.configuration.OverhaulHeatExchangerConfiguration;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulHeatExchanger.BlockElement;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulHeatExchanger.HeatExchangerRecipe;
import net.ncplanner.plannerator.planner.ncpf.design.OverhaulHeatExchangerDesign;
import net.ncplanner.plannerator.planner.ncpf.module.configuration.settings.OverhaulHeatExchangerSettingsModule;
import org.joml.Vector3d;
@RegisterWith(module = OverhaulModule.class)
public class OverhaulHeatExchanger extends CuboidalMultiblock<Block>{
    private static final OverhaulHeatExchangerSettingsModule DEFAULT_SETTINGS = new OverhaulHeatExchangerSettingsModule();
    public int numControllers, missingCasings;
    public int totalTubeCount, usefulTubeCount, activeTubeCount;
    public int totalNetworkCount, activeNetworkCount, contraflowNetworkCount;
    public double heatTransferRate, meanTempDiff;
    public double totalHeatTransferCoeff, meanHeatRetention;
    public double totalTubeInputRate, totalTubeOutputRate;
    public double totalShellInputRate, totalShellOutputRate;
    public HeatExchangerRecipe shellRecipe;
    public Block masterShellInlet;
    public boolean structureValid;
    public final List<TubeNetwork> networks = new ArrayList<>();
    public final Map<BlockPos, Vector3d> shellFlowMap = new HashMap<>();
    public final List<String> errors = new ArrayList<>();
    private int calcStep;
    private Task calcCasing, calcNetworks, calcShell, calcThermal;
    public OverhaulHeatExchanger(){
        this(null);
    }
    public OverhaulHeatExchanger(NCPFConfigurationContainer configuration){
        this(configuration, 5, 3, 5);
    }
    public OverhaulHeatExchanger(NCPFConfigurationContainer configuration, int x, int y, int z){
        super(configuration, x, y, z);
    }
    @Override
    public OverhaulHeatExchanger newInstance(NCPFConfigurationContainer configuration, int x, int y, int z){
        return new OverhaulHeatExchanger(configuration, x, y, z);
    }
    @Override
    public Multiblock<Block> newInstance(NCPFConfigurationContainer configuration){
        return new OverhaulHeatExchanger(configuration);
    }
    @Override
    public String getDefinitionName(){
        return "Overhaul Heat Exchanger";
    }
    @Override
    public boolean canBePlacedWithinCasing(Block b){
        return b.isTube()||b.isBaffle();
    }
    @Override
    public boolean canBePlacedInCasingEdge(Block b){
        return b.isCasing()&&b.template.casing!=null&&b.template.casing.edge;
    }
    @Override
    public boolean canBePlacedInCasingFace(Block b){
        return b.isCasing();
    }
    @Override
    public int getMinX(){
        return getSettings().minSize;
    }
    @Override
    public int getMinY(){
        return getSettings().minSize;
    }
    @Override
    public int getMinZ(){
        return getSettings().minSize;
    }
    @Override
    public int getMaxX(){
        return getSettings().maxSize;
    }
    @Override
    public int getMaxY(){
        return getSettings().maxSize;
    }
    @Override
    public int getMaxZ(){
        return getSettings().maxSize;
    }
    @Override
    public void buildDefaultCasing(){
        Block casing = null;
        Block glass = null;
        Block controller = null;
        for(BlockElement template : getSpecificConfiguration().blocks){
            if(isPlainCasing(template)){
                if(template.casing.edge)casing = new Block(getConfiguration(), null, template);
                else glass = new Block(getConfiguration(), null, template);
            }
            if(template.controller!=null)controller = new Block(getConfiguration(), null, template);
        }
        final Block theCasing = casing;
        final Block theGlass = glass==null?casing:glass;
        final Block theController = controller;
        boolean[] hasController = new boolean[1];
        forEachCasingFacePosition((pos) -> {
            Block b = getBlock(pos);
            if(b!=null&&b.isController())hasController[0] = true;
        });
        forEachCasingFacePosition((pos) -> {
            if(hasController[0]||theController==null)return;
            Block b = getBlock(pos);
            if(b==null||isPlainCasing(b.template)){
                setBlock(pos, theController);
                hasController[0] = true;
            }
        });
        forEachCasingEdgePosition((pos) -> {
            if(getBlock(pos)!=null)return;
            setBlock(pos, theCasing);
        });
        forEachCasingFacePosition((pos) -> {
            if(getBlock(pos)!=null)return;
            setBlock(pos, theGlass);
        });
    }
    private static boolean isPlainCasing(BlockElement template){
        return template.casing!=null&&template.controller==null&&template.inlet==null&&template.outlet==null&&template.port==null;
    }
    @Override
    public void getAvailableBlocks(List<Block> blocks){
        if(getSpecificConfiguration()==null)return;
        for(BlockElement block : getSpecificConfiguration().blocks){
            blocks.add(new Block(getConfiguration(), null, block));
        }
    }
    @Override
    public void genCalcSubtasks(){
        calcStep = 0;
        calcCasing = calculateTask.addSubtask(new Task("Validating Casing"));
        calcNetworks = calculateTask.addSubtask(new Task("Analyzing Tube Networks"));
        calcShell = calculateTask.addSubtask(new Task("Calculating Shell & Tube Flows"));
        calcThermal = calculateTask.addSubtask(new Task("Calculating Heat Transfer"));
    }
    private Map<BlockPos, Block> tubeMap;
    private Map<BlockPos, Block> baffleMap;
    private Map<BlockPos, Block> inletMap;
    private Map<BlockPos, Block> outletMap;
    private Set<BlockPos> tubeInletPosSet;
    private Set<BlockPos> tubeOutletPosSet;
    private Set<BlockPos> shellInletPosSet;
    private Set<BlockPos> shellOutletPosSet;
    @Override
    public boolean doCalculationStep(List<Block> blocks, boolean addDecals){
        switch(calcStep++){
            case 0:
                clearData(getBlocks());
                structureValid = true;
                tubeMap = new LinkedHashMap<>();
                baffleMap = new LinkedHashMap<>();
                inletMap = new LinkedHashMap<>();
                outletMap = new LinkedHashMap<>();
                tubeInletPosSet = new LinkedHashSet<>();
                tubeOutletPosSet = new LinkedHashSet<>();
                shellInletPosSet = new LinkedHashSet<>();
                shellOutletPosSet = new LinkedHashSet<>();

                forEachCasingPosition((pos) -> {
                    Block block = getBlock(pos);
                    if(block==null){
                        missingCasings++;
                        if(addDecals)decals.enqueue(new MissingCasingDecal(pos));
                        return;
                    }
                    int boundaries = (pos.x==0||pos.x==getExternalWidth()-1?1:0)
                            +(pos.y==0||pos.y==getExternalHeight()-1?1:0)
                            +(pos.z==0||pos.z==getExternalDepth()-1?1:0);
                    boolean valid = boundaries>1?canBePlacedInCasingEdge(block):canBePlacedInCasingFace(block);
                    if(block.isController())numControllers++;
                    block.valid = valid;
                    if(!valid){
                        block.diagnostic = "Invalid casing block placement";
                        if(addDecals)decals.enqueue(new BlockInvalidDecal(pos));
                        addError("Invalid casing block placement at "+pos);
                    }else{
                        if(block.isInlet())inletMap.put(pos, block);
                        if(block.isOutlet())outletMap.put(pos, block);
                    }
                });
                forEachInternalPosition((pos) -> {
                    Block block = getBlock(pos);
                    if(block==null)return;
                    if(block.isTube()){
                        tubeMap.put(pos, block);
                        block.valid = true;
                    }else if(block.isBaffle()){
                        baffleMap.put(pos, block);
                        block.valid = true;
                    }else{
                        block.valid = false;
                        block.diagnostic = "Invalid interior block";
                        if(addDecals)decals.enqueue(new BlockInvalidDecal(pos));
                        addError("Invalid interior block at "+pos);
                    }
                });
                totalTubeCount = tubeMap.size();
                if(numControllers!=1)addError(numControllers==0?"No controller!":"Too many controllers!");
                if(missingCasings>0)addError("Casing incomplete! (Missing "+missingCasings+")");
                calcCasing.finish();
                return true;
            case 1:
                // Discover tube networks via mutually open faces
                Set<BlockPos> visitedTubes = new HashSet<>();
                int netId = 1;
                for(BlockPos startPos : tubeMap.keySet()){
                    if(visitedTubes.contains(startPos))continue;
                    TubeNetwork network = new TubeNetwork(netId++);
                    Queue<BlockPos> queue = new ArrayDeque<>();
                    visitedTubes.add(startPos);
                    queue.add(startPos);
                    while(!queue.isEmpty()){
                        BlockPos pos = queue.poll();
                        Block tube = tubeMap.get(pos);
                        tube.network = network;
                        network.tubePositions.add(pos);
                        for(Direction dir : Direction.values()){
                            if(!tube.isOpen(dir))continue;
                            BlockPos neighborPos = pos.offset(dir);
                            Block inlet = inletMap.get(neighborPos);
                            if(inlet!=null){
                                tubeInletPosSet.add(neighborPos);
                                network.inletPositions.add(neighborPos);
                                inlet.network = network;
                                continue;
                            }
                            Block outlet = outletMap.get(neighborPos);
                            if(outlet!=null){
                                tubeOutletPosSet.add(neighborPos);
                                network.outletPositions.add(neighborPos);
                                outlet.network = network;
                                continue;
                            }
                            Block otherTube = tubeMap.get(neighborPos);
                            if(otherTube!=null&&otherTube.isOpen(dir.getOpposite())){
                                if(visitedTubes.add(neighborPos)){
                                    queue.add(neighborPos);
                                }
                                continue;
                            }
                            // Dangling or mismatched open face!
                            tube.danglingFaces.add(dir);
                            tube.valid = false;
                            tube.diagnostic = otherTube!=null
                                    ?"Mismatched tube connection on "+TubeSetting.propertyName(dir)+" face"
                                    :"Dangling open tube on "+TubeSetting.propertyName(dir)+" face";
                            if(addDecals)decals.enqueue(new BlockInvalidDecal(pos));
                            addError(tube.diagnostic+" at "+pos);
                        }
                    }
                    // Pick deterministic master inlet (preferring one with a recipe, then lexicographical pos)
                    List<BlockPos> sortedInlets = new ArrayList<>(network.inletPositions);
                    sortedInlets.sort(POS_COMPARATOR);
                    for(BlockPos ip : sortedInlets){
                        Block in = inletMap.get(ip);
                        if(network.masterInlet==null)network.masterInlet = in;
                        if(network.recipe==null&&in.recipe!=null){
                            network.masterInlet = in;
                            network.recipe = in.recipe;
                        }
                    }
                    if(network.inletPositions.isEmpty()||network.outletPositions.isEmpty()){
                        String msg = network.inletPositions.isEmpty()&&network.outletPositions.isEmpty()
                                ?"Tube network #"+network.id+" has no inlet or outlet"
                                :(network.inletPositions.isEmpty()
                                    ?"Tube network #"+network.id+" has no inlet"
                                    :"Tube network #"+network.id+" has no outlet");
                        addError(msg);
                        for(BlockPos tp : network.tubePositions){
                            Block tb = tubeMap.get(tp);
                            tb.valid = false;
                            if(tb.diagnostic==null)tb.diagnostic = msg;
                            if(addDecals)decals.enqueue(new BlockInvalidDecal(tp));
                        }
                    }
                    networks.add(network);
                }
                totalNetworkCount = networks.size();
                calcNetworks.finish();
                return true;
            case 2:
                // Identify shell inlets and outlets
                for(BlockPos ip : inletMap.keySet()){
                    if(!tubeInletPosSet.contains(ip)){
                        shellInletPosSet.add(ip);
                        inletMap.get(ip).shellInletOrOutlet = true;
                    }
                }
                for(BlockPos op : outletMap.keySet()){
                    if(!tubeOutletPosSet.contains(op)){
                        shellOutletPosSet.add(op);
                        outletMap.get(op).shellInletOrOutlet = true;
                    }
                }
                // Pick master shell inlet
                List<BlockPos> sortedShellInlets = new ArrayList<>(shellInletPosSet);
                sortedShellInlets.sort(POS_COMPARATOR);
                for(BlockPos ip : sortedShellInlets){
                    Block in = inletMap.get(ip);
                    if(masterShellInlet==null)masterShellInlet = in;
                    if(shellRecipe==null&&in.recipe!=null){
                        masterShellInlet = in;
                        shellRecipe = in.recipe;
                    }
                }

                // Compute tube flows for each network
                for(TubeNetwork network : networks){
                    if(network.inletPositions.isEmpty()||network.outletPositions.isEmpty())continue;
                    Map<BlockPos, Set<Vector3d>> tFlow = HeatExchangerFlowHelper.getFlowMap(
                            network.inletPositions,
                            network.outletPositions,
                            (pos) -> network.tubePositions.contains(pos)?(dir -> tubeMap.get(pos).getTubeSetting(dir)):null,
                            TubeSetting::isOpen,
                            (pos, dir) -> network.tubePositions.contains(pos));
                    for(Map.Entry<BlockPos, Set<Vector3d>> e : tFlow.entrySet()){
                        Block tb = tubeMap.get(e.getKey());
                        if(tb!=null)tb.tubeFlow = HeatExchangerFlowHelper.averageNormalized(e.getValue());
                    }
                }

                // Validate shell inlets/outlets & flood-fill shell space
                if(shellInletPosSet.isEmpty()||shellOutletPosSet.isEmpty()){
                    addError(shellInletPosSet.isEmpty()&&shellOutletPosSet.isEmpty()
                            ?"Heat Exchanger needs at least one shell inlet and one shell outlet"
                            :(shellInletPosSet.isEmpty()?"Missing shell inlet":"Missing shell outlet"));
                }else{
                    Set<BlockPos> shellPosSet = new HashSet<>();
                    Queue<BlockPos> shellQueue = new ArrayDeque<>();
                    boolean blockedPort = false;
                    for(BlockPos ip : shellInletPosSet){
                        BlockPos clamped = clampToInterior(ip);
                        if(baffleMap.containsKey(clamped)){
                            blockedPort = true;
                            Block in = inletMap.get(ip);
                            in.valid = false;
                            in.diagnostic = "Shell inlet is blocked by a shell baffle";
                            if(addDecals)decals.enqueue(new BlockInvalidDecal(ip));
                            addError("Shell inlet at "+ip+" is blocked by a baffle");
                        }else if(shellPosSet.add(clamped)){
                            shellQueue.add(clamped);
                        }
                    }
                    for(BlockPos op : shellOutletPosSet){
                        BlockPos clamped = clampToInterior(op);
                        if(baffleMap.containsKey(clamped)){
                            blockedPort = true;
                            Block out = outletMap.get(op);
                            out.valid = false;
                            out.diagnostic = "Shell outlet is blocked by a shell baffle";
                            if(addDecals)decals.enqueue(new BlockInvalidDecal(op));
                            addError("Shell outlet at "+op+" is blocked by a baffle");
                        }
                    }
                    while(!shellQueue.isEmpty()){
                        BlockPos pos = shellQueue.poll();
                        Block tube = tubeMap.get(pos);
                        for(Direction dir : Direction.values()){
                            if(tube!=null&&tube.isBaffle(dir))continue;
                            BlockPos next = pos.offset(dir);
                            if(!isInInterior(next)||shellPosSet.contains(next)||baffleMap.containsKey(next))continue;
                            Block nextTube = tubeMap.get(next);
                            if(nextTube!=null&&nextTube.isBaffle(dir.getOpposite()))continue;
                            shellPosSet.add(next);
                            shellQueue.add(next);
                        }
                    }
                    int interiorVolume = getInternalWidth()*getInternalHeight()*getInternalDepth();
                    if(!blockedPort&&shellPosSet.size()+baffleMap.size()!=interiorVolume){
                        addError("Blocked shell region! Some interior space is unreachable from shell inlets ("
                                +(interiorVolume-shellPosSet.size()-baffleMap.size())+" unreachable cells)");
                    }

                    // Compute shell flow map
                    Map<BlockPos, Set<Vector3d>> sFlow = HeatExchangerFlowHelper.getFlowMap(
                            shellInletPosSet,
                            shellOutletPosSet,
                            (pos) -> tubeMap.containsKey(pos)?(dir -> tubeMap.get(pos).getTubeSetting(dir)):null,
                            (s) -> !s.isBaffle(),
                            (pos, dir) -> shellPosSet.contains(pos)&&(!tubeMap.containsKey(pos)||!tubeMap.get(pos).isBaffle(dir.getOpposite())));
                    for(Map.Entry<BlockPos, Set<Vector3d>> e : sFlow.entrySet()){
                        Vector3d avg = HeatExchangerFlowHelper.averageNormalized(e.getValue());
                        shellFlowMap.put(e.getKey(), avg);
                        Block tb = tubeMap.get(e.getKey());
                        if(tb!=null&&tb.tubeFlow!=null){
                            tb.shellFlow = avg;
                        }
                    }
                }
                calcShell.finish();
                return true;
            case 3:
                // Compute per-network flow stats & nominal thermal performance
                int maxSize = Math.max(1, getSettings().maxSize);
                double totalTempDiffWeighted = 0;
                int totalActiveContact = 0;
                double totalUsefulHTC = 0;
                double totalUsefulHeatingHTC = 0;

                for(TubeNetwork network : networks){
                    network.usefulTubeCount = 0;
                    network.tubeFlow.set(0, 0, 0);
                    network.shellFlow.set(0, 0, 0);
                    network.flowCosine = 0;
                    network.baseHeatingMultiplier = 0;
                    network.baseCoolingMultiplier = 0;

                    for(BlockPos tp : network.tubePositions){
                        Block tb = tubeMap.get(tp);
                        if(tb.tubeFlow!=null&&tb.shellFlow!=null){
                            tb.useful = true;
                            network.usefulTubeCount++;
                            usefulTubeCount++;
                            network.tubeFlow.add(tb.tubeFlow);
                            network.shellFlow.add(tb.shellFlow);
                            network.flowCosine += tb.tubeFlow.dot(tb.shellFlow);
                            double htc = tb.template.tube.heatTransferCoefficient;
                            double ret = tb.template.tube.heatRetentionMultiplier;
                            network.baseHeatingMultiplier += htc*ret;
                            network.baseCoolingMultiplier += htc;
                        }else if(tb.diagnostic==null){
                            if(tb.tubeFlow==null)tb.diagnostic = "No shortest-path tube flow through this tube";
                            else tb.diagnostic = "No shortest-path shell flow reaches this tube";
                        }
                    }
                    if(network.usefulTubeCount>0){
                        network.tubeFlow.div(network.usefulTubeCount);
                        network.shellFlow.div(network.usefulTubeCount);
                        network.flowCosine /= network.usefulTubeCount;
                    }
                    network.contraflow = network.usefulTubeCount>0&&network.flowCosine<(1.0/maxSize);
                    if(network.contraflow)contraflowNetworkCount++;
                    totalUsefulHTC += network.baseCoolingMultiplier;
                    totalUsefulHeatingHTC += network.baseHeatingMultiplier;

                    // Evaluate recipe pair against shell recipe
                    evaluateNetworkThermal(network);
                    if(network.active){
                        activeNetworkCount++;
                        activeTubeCount += network.usefulTubeCount;
                        heatTransferRate += network.heatTransferRate;
                        totalTubeInputRate += network.tubeInputRate;
                        totalTubeOutputRate += network.tubeOutputRate;
                        totalShellInputRate += network.shellInputRate;
                        totalShellOutputRate += network.shellOutputRate;
                        totalTempDiffWeighted += network.absMeanTempDiff*network.usefulTubeCount;
                        totalActiveContact += network.usefulTubeCount;
                        for(BlockPos tp : network.tubePositions){
                            Block tb = tubeMap.get(tp);
                            if(tb.useful){
                                tb.active = true;
                                if(addDecals)decals.enqueue(new BlockValidDecal(tp));
                            }
                        }
                    }else if(network.inactiveReason!=null){
                        for(BlockPos tp : network.tubePositions){
                            Block tb = tubeMap.get(tp);
                            if(tb.useful&&tb.diagnostic==null)tb.diagnostic = network.inactiveReason;
                        }
                    }
                }
                if(totalActiveContact>0){
                    meanTempDiff = totalTempDiffWeighted/totalActiveContact;
                }
                totalHeatTransferCoeff = totalUsefulHTC;
                meanHeatRetention = totalUsefulHTC>0?totalUsefulHeatingHTC/totalUsefulHTC:0;
                calcThermal.finish();
                return false;
            default:
                throw new IllegalStateException("Invalid calculation step: "+calcStep);
        }
    }
    private void evaluateNetworkThermal(TubeNetwork network){
        if(!structureValid){
            network.inactiveReason = "Structure is incomplete or invalid";
            return;
        }
        if(network.usefulTubeCount<=0){
            network.inactiveReason = "No useful tubes with both tube and shell flow";
            return;
        }
        if(shellRecipe==null||shellRecipe.stats==null){
            network.inactiveReason = "Select a recipe on a shell inlet";
            return;
        }
        if(network.recipe==null||network.recipe.stats==null){
            network.inactiveReason = "Select a recipe on this network's tube inlet";
            return;
        }
        boolean tubeIsHeating = network.recipe.stats.isHeating();
        boolean shellIsHeating = shellRecipe.stats.isHeating();
        if(tubeIsHeating==shellIsHeating){
            network.inactiveReason = tubeIsHeating
                    ?"Both tube and shell recipes are heating (need one heating, one cooling)"
                    :"Both tube and shell recipes are cooling (need one heating, one cooling)";
            return;
        }
        int shellInT = shellRecipe.stats.inputTemperature;
        int shellOutT = shellRecipe.stats.outputTemperature;
        int tubeInT = network.recipe.stats.inputTemperature;
        int tubeOutT = network.recipe.stats.outputTemperature;

        int inputEndShellT = network.contraflow?shellOutT:shellInT;
        int outputEndShellT = network.contraflow?shellInT:shellOutT;
        int inletTempDiff = tubeInT-inputEndShellT;
        int outletTempDiff = tubeOutT-outputEndShellT;
        int sumTempDiff = inletTempDiff+outletTempDiff;
        if(sumTempDiff==0){
            network.inactiveReason = "Zero temperature difference between tube and shell fluids";
            return;
        }
        boolean heating = sumTempDiff<0;
        if(tubeIsHeating!=heating){
            network.inactiveReason = "Temperature gradient opposes recipe heating/cooling direction";
            return;
        }
        if((inletTempDiff>0&&outletTempDiff<0)||(inletTempDiff<0&&outletTempDiff>0)){
            network.inactiveReason = "Temperatures cross over (try contraflow or different fluids)";
            return;
        }
        double absMeanTempDiff = getAbsMeanTempDiff(inletTempDiff, outletTempDiff);
        double tubeDirMult = network.recipe.stats.getFlowDirectionMultiplier(network.tubeFlow.x, network.tubeFlow.y, network.tubeFlow.z);
        double shellDirMult = shellRecipe.stats.getFlowDirectionMultiplier(network.shellFlow.x, network.shellFlow.y, network.shellFlow.z);
        double sharedTransferRate = absMeanTempDiff*tubeDirMult*shellDirMult;
        if(sharedTransferRate<=0){
            network.inactiveReason = "Zero transfer rate after flow direction multiplier";
            return;
        }
        double tubeRecipeRateMult = heating?network.baseHeatingMultiplier:network.baseCoolingMultiplier;
        double shellRecipeRateMult = heating?network.baseCoolingMultiplier:network.baseHeatingMultiplier;
        double heatTransferMult = network.baseCoolingMultiplier;

        network.active = true;
        network.absMeanTempDiff = absMeanTempDiff;
        network.heatTransferRate = sharedTransferRate*heatTransferMult;

        double tubeHeatDiff = Math.max(1e-6, network.recipe.stats.heatDifference);
        double shellHeatDiff = Math.max(1e-6, shellRecipe.stats.heatDifference);
        network.tubeRecipeRate = (sharedTransferRate*tubeRecipeRateMult)/tubeHeatDiff;
        network.shellRecipeRate = (sharedTransferRate*shellRecipeRateMult)/shellHeatDiff;

        int tubeInAmt = firstFluidAmount(network.recipe.getRecipeDefinition().inputs);
        int tubeOutAmt = firstFluidAmount(network.recipe.getRecipeDefinition().outputs);
        int shellInAmt = firstFluidAmount(shellRecipe.getRecipeDefinition().inputs);
        int shellOutAmt = firstFluidAmount(shellRecipe.getRecipeDefinition().outputs);

        network.tubeInputRate = network.tubeRecipeRate*tubeInAmt;
        network.tubeOutputRate = network.tubeRecipeRate*tubeOutAmt;
        network.shellInputRate = network.shellRecipeRate*shellInAmt;
        network.shellOutputRate = network.shellRecipeRate*shellOutAmt;
    }
    private static int firstFluidAmount(Set<NCPFElementStack> stacks){
        if(stacks==null||stacks.isEmpty())return 1;
        return Math.max(1, stacks.iterator().next().amount);
    }
    public double getAbsMeanTempDiff(int inTempDiff, int outTempDiff){
        if(getSettings().lmtd&&inTempDiff!=outTempDiff){
            if(inTempDiff==0||outTempDiff==0)return 0;
            double a = Math.abs(inTempDiff);
            double b = Math.abs(outTempDiff);
            return (a-b)/Math.log(a/b);
        }
        return Math.abs(0.5*(inTempDiff+outTempDiff));
    }
    public boolean isInInterior(BlockPos pos){
        return pos.x>=1&&pos.x<=getInternalWidth()
                &&pos.y>=1&&pos.y<=getInternalHeight()
                &&pos.z>=1&&pos.z<=getInternalDepth();
    }
    public BlockPos clampToInterior(BlockPos pos){
        int cx = Math.max(1, Math.min(getInternalWidth(), pos.x));
        int cy = Math.max(1, Math.min(getInternalHeight(), pos.y));
        int cz = Math.max(1, Math.min(getInternalDepth(), pos.z));
        return new BlockPos(cx, cy, cz);
    }
    private void addError(String error){
        structureValid = false;
        if(!errors.contains(error))errors.add(error);
    }
    private static final Comparator<BlockPos> POS_COMPARATOR = (a, b) -> {
        if(a.x!=b.x)return Integer.compare(a.x, b.x);
        if(a.y!=b.y)return Integer.compare(a.y, b.y);
        return Integer.compare(a.z, b.z);
    };
    @Override
    public OverhaulHeatExchangerConfiguration getSpecificConfiguration(){
        NCPFConfigurationContainer conf = getConfiguration();
        if(conf==null)return null;
        return conf.getConfiguration(OverhaulHeatExchangerConfiguration::new);
    }
    public OverhaulHeatExchangerSettingsModule getSettings(){
        OverhaulHeatExchangerConfiguration conf = getSpecificConfiguration();
        return conf==null||conf.settings==null?DEFAULT_SETTINGS:conf.settings;
    }
    @Override
    public boolean exists(){
        return getSpecificConfiguration()!=null;
    }
    @Override
    public FormattedText getTooltip(boolean full){
        if(this.showDetails!=null)full = this.showDetails;
        FormattedText tip = new FormattedText();
        if(!errors.isEmpty()){
            StringBuilder errText = new StringBuilder();
            int shown = 0;
            for(String err : errors){
                if(shown++>=6){
                    errText.append("... and ").append(errors.size()-6).append(" more errors\n");
                    break;
                }
                errText.append(err).append("\n");
            }
            tip.addText(errText.append("\n").toString(), Core.theme.getTooltipInvalidTextColor());
        }
        StringBuilder main = new StringBuilder();
        if(heatTransferRate>0){
            main.append("Heat Transfer: ").append(TubeNetwork.fmt(heatTransferRate)).append(" H/t (").append(TubeNetwork.fmt(totalHeatTransferCoeff)).append(" H/K/t)");
        }else{
            main.append("Heat Transfer: ").append(TubeNetwork.fmt(totalHeatTransferCoeff)).append(" H/K/t");
        }
        main.append("\nHeat Retention: ").append(Math.round(meanHeatRetention*100)).append("%");
        if(meanTempDiff>0){
            main.append("\nMean Temp Diff: ").append(TubeNetwork.fmt(meanTempDiff)).append(" K");
        }
        int usefulPct = totalTubeCount>0?(int)Math.round(100.0*usefulTubeCount/totalTubeCount):0;
        main.append("\nUseful Tubes: ").append(usefulTubeCount).append("/").append(totalTubeCount).append(" (").append(usefulPct).append("%)");
        if(networks.size()==1){
            TubeNetwork single = networks.get(0);
            if(single.usefulTubeCount>0){
                main.append("\nFlow Type: ").append(single.contraflow?"Countercurrent":"Cocurrent");
            }
            if(!single.active&&single.inactiveReason!=null){
                main.append("\nStatus: ").append(single.inactiveReason);
            }
        }else if(!networks.isEmpty()){
            main.append("\nNetworks: ").append(activeNetworkCount==totalNetworkCount?totalNetworkCount:(activeNetworkCount+"/"+totalNetworkCount+" active"));
        }
        if(shellRecipe!=null){
            main.append("\nShell: ").append(shellRecipe.getDisplayName());
            if(totalShellInputRate>0||totalShellOutputRate>0){
                main.append(" (").append(TubeNetwork.fmt(totalShellInputRate)).append(" -> ").append(TubeNetwork.fmt(totalShellOutputRate)).append(" mB/t)");
            }
        }else{
            main.append("\nShell: No Recipe");
        }
        if(networks.size()==1){
            TubeNetwork single = networks.get(0);
            if(single.recipe!=null){
                main.append("\nTube: ").append(single.recipe.getDisplayName());
                if(single.active){
                    main.append(" (").append(TubeNetwork.fmt(single.tubeInputRate)).append(" -> ").append(TubeNetwork.fmt(single.tubeOutputRate)).append(" mB/t)");
                }
            }else{
                main.append("\nTube: No Recipe");
            }
        }
        tip.addText(main.toString(), Core.theme.getTooltipTextColor());
        String modTip = getModuleTooltip();
        if(modTip!=null&&!modTip.isEmpty())tip.addText("\n"+modTip);

        if(full&&networks.size()>1){
            Map<String, Integer> counts = new LinkedHashMap<>();
            Map<String, Color> colors = new HashMap<>();
            for(TubeNetwork net : networks){
                String str = net.getTooltip();
                counts.put(str, counts.getOrDefault(str, 0)+1);
                if(!net.active){
                    colors.put(str, Core.theme.getTooltipInvalidTextColor());
                }
            }
            for(Map.Entry<String, Integer> entry : counts.entrySet()){
                String str = entry.getKey();
                int count = entry.getValue();
                String block = count==1?"\n\n"+str:"\n\n"+count+" similar networks:\n"+str;
                tip.addText(block, colors.get(str));
            }
        }
        return tip;
    }
    @Override
    public String getBotTooltip(){
        return getTooltip(false).toString();
    }
    @Override
    public void clearData(List<Block> blocks){
        super.clearData(blocks);
        numControllers = missingCasings = 0;
        totalTubeCount = usefulTubeCount = activeTubeCount = 0;
        totalNetworkCount = activeNetworkCount = contraflowNetworkCount = 0;
        heatTransferRate = meanTempDiff = 0;
        totalHeatTransferCoeff = meanHeatRetention = 0;
        totalTubeInputRate = totalTubeOutputRate = 0;
        totalShellInputRate = totalShellOutputRate = 0;
        shellRecipe = null;
        masterShellInlet = null;
        structureValid = false;
        networks.clear();
        shellFlowMap.clear();
        errors.clear();
    }
    @Override
    public boolean validate(){
        return false;
    }
    @Override
    public void getSuggestors(ArrayList<Suggestor> suggestors){}
    @Override
    protected void getExtraParts(ArrayList<PartCount> parts){}
    @Override
    public String getDescriptionTooltip(){
        return "Overhaul Heat Exchangers transfer heat between tube networks and shell fluid in NuclearCraft: Overhauled.\nDraw connected tubes with Pencil/Line and paint shell/face baffles with Shell Baffle.";
    }
    @Override
    public OverhaulHeatExchanger blankCopy(){
        return new OverhaulHeatExchanger(getConfiguration(), getInternalWidth(), getInternalHeight(), getInternalDepth());
    }
    @Override
    public OverhaulHeatExchanger doCopy(){
        OverhaulHeatExchanger copy = blankCopy();
        forEachPosition((pos) -> {
            Block b = getBlock(pos);
            if(b!=null)copy.setBlockExact(pos, (Block)b.copy());
        });
        return copy;
    }
    @Override
    public String getGeneralName(){
        return "Heat Exchanger";
    }
    @Override
    protected boolean isCompatible(Multiblock<Block> other){
        return other instanceof OverhaulHeatExchanger;
    }
    @Override
    public OverhaulHeatExchangerDesign convertToDesign(){
        OverhaulHeatExchangerDesign design = new OverhaulHeatExchangerDesign(Core.project, x, y, z);
        forEachPosition((pos) -> {
            Block block = getBlock(pos);
            if(block!=null){
                design.design[pos.x][pos.y][pos.z] = block.template;
                if(block.isInlet())design.recipes[pos.x][pos.y][pos.z] = block.recipe;
                if(block.hasMultipart())design.multipart[pos.x][pos.y][pos.z] = block.getMultipartSelections();
            }
        });
        return design;
    }
    @Override
    public NCPFElement[] getMultiblockRecipes(){
        return new NCPFElement[0];
    }
    @Override
    public void setMultiblockRecipe(int recipeType, NCPFElement recipe){}
    @Override
    public String getPreviewTexture(){
        return "multiblocks/overhaul_heat_exchanger";
    }
    @Override
    public <T extends net.ncplanner.plannerator.multiblock.generator.lite.LiteMultiblock> T compile(){
        return null;
    }
    public boolean isValid(Block block, BlockPos pos){
        if(block==null)return true;
        int boundaries = (pos.x==0||pos.x==getExternalWidth()-1?1:0)
                +(pos.y==0||pos.y==getExternalHeight()-1?1:0)
                +(pos.z==0||pos.z==getExternalDepth()-1?1:0);
        if(boundaries==0)return canBePlacedWithinCasing(block);
        if(boundaries==1)return canBePlacedInCasingFace(block);
        return canBePlacedInCasingEdge(block);
    }
}
