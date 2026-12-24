package net.ncplanner.plannerator.multiblock.overhaul.condenser;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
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
import net.ncplanner.plannerator.multiblock.generator.lite.overhaulCondenser.CompiledOverhaulCondenserConfiguration;
import net.ncplanner.plannerator.multiblock.generator.lite.overhaulCondenser.LiteOverhaulCondenser;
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
import net.ncplanner.plannerator.planner.ncpf.configuration.OverhaulCondenserConfiguration;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulCondenser.BlockElement;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulCondenser.CondenserRecipe;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulCondenser.DissipationFluid;
import net.ncplanner.plannerator.planner.ncpf.design.OverhaulCondenserDesign;
import net.ncplanner.plannerator.planner.ncpf.module.GlobalElementsModule;
import net.ncplanner.plannerator.planner.ncpf.module.configuration.settings.OverhaulCondenserSettingsModule;
@RegisterWith(module = OverhaulModule.class)
public class OverhaulCondenser extends CuboidalMultiblock<Block>{
    private static final OverhaulCondenserSettingsModule DEFAULT_SETTINGS = new OverhaulCondenserSettingsModule();
    public DissipationFluid dissipationFluid;
    public final List<TubeNetwork> networks = new CopyOnWriteArrayList<>();
    public int numControllers, missingCasings, totalTubes, totalUsefulTubes;
    public int shellInletCount, shellOutletCount;
    public int shellCapacity;
    /**
     * Shell dissipation fluid tank fill fraction in [0, 1]; defaults to 1.0 (steady-state full shell) when unlinked.
     */
    public double shellFillLevel = 1.0;
    public double totalCoolingRate, totalInputRate, totalOutputRate;
    public boolean structureValid;
    public final List<String> errors = new CopyOnWriteArrayList<>();
    private int calcStep;
    private Task calcCasing, calcNetworks, calcStats;
    public OverhaulCondenser(){
        this(null);
    }
    public OverhaulCondenser(NCPFConfigurationContainer configuration){
        this(configuration, 3, 3, 3, null);
    }
    public OverhaulCondenser(NCPFConfigurationContainer configuration, int x, int y, int z, DissipationFluid dissipationFluid){
        super(configuration, x, y, z);
        this.dissipationFluid = dissipationFluid==null?defaultDissipationFluid():dissipationFluid;
    }
    private DissipationFluid defaultDissipationFluid(){
        if(!exists())return null;
        OverhaulCondenserConfiguration cfg = getSpecificConfiguration();
        if(cfg==null||cfg.dissipationFluids.isEmpty())return null;
        for(DissipationFluid f : cfg.dissipationFluids){
            if("water".equals(f.definition.toString())||"Water".equalsIgnoreCase(f.getDisplayName()))return f;
        }
        return cfg.dissipationFluids.get(0);
    }
    @Override
    public OverhaulCondenser newInstance(NCPFConfigurationContainer configuration, int x, int y, int z){
        return new OverhaulCondenser(configuration, x, y, z, null);
    }
    @Override
    public boolean canBePlacedWithinCasing(Block b){
        return b.isTube();
    }
    @Override
    public boolean canBePlacedInCasingEdge(Block b){
        return b.isCasing()&&b.template.casing!=null&&b.template.casing.edge;
    }
    @Override
    public boolean canBePlacedInCasingFace(Block b){
        return b.isCasing();
    }
    public boolean isInInterior(BlockPos pos){
        return pos!=null&&pos.x>=1&&pos.x<=x&&pos.y>=1&&pos.y<=y&&pos.z>=1&&pos.z<=z;
    }
    @Override
    public void setBlock(BlockPos pos, Block block){
        super.setBlock(pos, block);
        Block placed = contains(pos)?getBlock(pos):null;
        if(placed!=null&&placed.isInlet()&&placed.recipe==null&&!placed.template.recipes.isEmpty()){
            placed.recipe = placed.template.recipes.get(0);
        }
    }
    @Override
    public void getEditorSpaces(ArrayList<EditorSpace<Block>> editorSpaces){
        ArrayList<EditorSpace<Block>> casingSpaces = new ArrayList<>();
        super.getEditorSpaces(casingSpaces);
        EditorSpace<Block> casingSpace = casingSpaces.get(0);
        editorSpaces.add(new EditorSpace<Block>(0, 0, 0, x+1, y+1, z+1){
            @Override
            public boolean isSpaceValid(Block block, BlockPos pos){
                if(block==null)return true;
                return casingSpace.isSpaceValid(block, pos);
            }
            @Override
            public void createComponents(MenuEdit editor, ArrayList<Component> comps, int cellSize){
                for(int y = 0; y<=OverhaulCondenser.this.y+1; y++){
                    comps.add(new MenuComponentEditorGrid(0, 0, cellSize, editor, OverhaulCondenser.this, this, 0, 0, OverhaulCondenser.this.x+1, OverhaulCondenser.this.z+1, Axis.Y, y));
                }
            }
        });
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
            Block block = getBlock(pos);
            if(block!=null&&block.isController())hasController[0] = true;
        });
        forEachCasingFacePosition((pos) -> {
            if(hasController[0]||theController==null)return;
            Block block = getBlock(pos);
            if(block==null||isPlainCasing(block.template)){
                super.setBlock(pos, theController);
                hasController[0] = true;
            }
        });
        forEachCasingEdgePosition((pos) -> {
            if(getBlock(pos)!=null)return;
            if(theCasing!=null)super.setBlock(pos, theCasing);
        });
        forEachCasingFacePosition((pos) -> {
            if(getBlock(pos)!=null)return;
            if(theGlass!=null)super.setBlock(pos, theGlass);
        });
    }
    private static boolean isPlainCasing(BlockElement template){
        return template.casing!=null&&template.controller==null
                &&template.inlet==null&&template.outlet==null&&template.port==null;
    }
    @Override
    public String getDefinitionName(){
        return "Overhaul Condenser";
    }
    @Override
    public Multiblock<Block> newInstance(NCPFConfigurationContainer configuration){
        return new OverhaulCondenser(configuration);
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
        calcCasing = calculateTask.addSubtask(new Task("Calculating Casing & Tubes"));
        calcNetworks = calculateTask.addSubtask(new Task("Calculating Tube Networks"));
        calcStats = calculateTask.addSubtask(new Task("Calculating Condensing Stats"));
    }
    @Override
    public boolean doCalculationStep(List<Block> blocks, boolean addDecals){
        switch(calcStep++){
            case 0:
                clearData(getBlocks());
                structureValid = true;
                shellCapacity = getExternalWidth()*getExternalHeight()*getExternalDepth()*1000;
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
                    setValid(block, valid, addDecals);
                    if(!valid)addError("Invalid casing block placement.");
                });
                if(numControllers!=1)addError(numControllers==0?"No controller!":"Too many controllers!");
                if(missingCasings>0)addError("Casing incomplete! (Missing "+missingCasings+")");
                forEachInternalPosition((pos) -> {
                    Block block = getBlock(pos);
                    if(block==null)return;
                    if(!block.isTube()){
                        setValid(block, false, addDecals);
                        addError("Invalid interior block (only tubes and air are allowed in condensers).");
                        return;
                    }
                    totalTubes++;
                    boolean tubeOk = true;
                    for(int i = 0; i<6; i++){
                        if(!block.isFaceOpen(i))continue;
                        BlockPos np = pos.offset(Block.indexToDirection(i));
                        Block neighbor = contains(np)?getBlock(np):null;
                        boolean connOk = false;
                        if(neighbor!=null){
                            if(neighbor.isInlet()||neighbor.isOutlet()){
                                connOk = neighbor.valid;
                            }else if(neighbor.isTube()){
                                connOk = neighbor.isFaceOpen(Block.oppositeIndex(i));
                            }
                        }
                        if(!connOk){
                            block.danglingFace[i] = true;
                            tubeOk = false;
                        }
                    }
                    block.valid = tubeOk;
                    if(!tubeOk){
                        addError("Dangling tube open face!");
                        if(addDecals)decals.enqueue(new BlockInvalidDecal(block.pos));
                    }
                });
                calcCasing.finish();
                return true;
            case 1:
                // Discover connected tube networks
                Set<BlockPos> visited = new HashSet<>();
                int netId = 1;
                forEachInternalPosition((pos) -> {
                    Block start = getBlock(pos);
                    if(start==null||!start.isTube()||visited.contains(pos))return;
                    TubeNetwork net = new TubeNetwork(networks.size()+1);
                    Queue<Block> q = new ArrayDeque<>();
                    visited.add(pos);
                    q.add(start);
                    while(!q.isEmpty()){
                        Block cur = q.poll();
                        net.tubes.add(cur);
                        cur.network = net;
                        for(int i = 0; i<6; i++){
                            if(!cur.isFaceOpen(i))continue;
                            BlockPos np = cur.pos.offset(Block.indexToDirection(i));
                            if(!contains(np))continue;
                            Block neighbor = getBlock(np);
                            if(neighbor==null)continue;
                            if(neighbor.isInlet()&&neighbor.valid){
                                if(!net.inlets.contains(neighbor))net.inlets.add(neighbor);
                                neighbor.network = net;
                            }else if(neighbor.isOutlet()&&neighbor.valid){
                                if(!net.outlets.contains(neighbor))net.outlets.add(neighbor);
                                neighbor.network = net;
                            }else if(neighbor.isTube()&&neighbor.isFaceOpen(Block.oppositeIndex(i))){
                                if(visited.add(np))q.add(neighbor);
                            }
                        }
                    }
                    net.inputCapacity = 32000*(net.tubes.size()+2);
                    net.outputCapacity = 8000*(net.tubes.size()+2);
                    boolean netValid = true;
                    if(net.inlets.isEmpty()){
                        addError("Tube network #"+net.id+" has no connected inlet!");
                        netValid = false;
                    }
                    if(net.outlets.isEmpty()){
                        addError("Tube network #"+net.id+" has no connected outlet!");
                        netValid = false;
                    }
                    net.valid = netValid;
                    for(Block t : net.tubes){
                        if(!netValid)t.valid = false;
                        if(addDecals)decals.enqueue(t.valid?new BlockValidDecal(t.pos):new BlockInvalidDecal(t.pos));
                    }
                    if(netValid){
                        computeNetworkFlow(net);
                        for(Block inlet : net.inlets){
                            if(inlet.recipe!=null){
                                net.recipe = inlet.recipe;
                                break;
                            }
                        }
                        if(net.recipe==null&&!net.inlets.isEmpty()&&!net.inlets.get(0).template.recipes.isEmpty()){
                            net.recipe = net.inlets.get(0).template.recipes.get(0);
                        }
                    }
                    networks.add(net);
                });
                // Count unconnected shell inlets/outlets
                forEachCasingFacePosition((pos) -> {
                    Block block = getBlock(pos);
                    if(block==null||!block.valid)return;
                    if(block.isInlet()&&block.network==null)shellInletCount++;
                    if(block.isOutlet()&&block.network==null)shellOutletCount++;
                });
                calcNetworks.finish();
                return true;
            case 2:
                if(dissipationFluid==null||dissipationFluid.stats==null){
                    addError("No dissipation fluid selected!");
                }
                int shellTemp = dissipationFluid!=null&&dissipationFluid.stats!=null?dissipationFluid.stats.temperature:300;
                boolean useLmtd = getSettings().lmtd;
                for(TubeNetwork net : networks){
                    totalUsefulTubes += net.usefulTubeCount;
                    if(!net.valid||net.recipe==null||net.recipe.stats==null||dissipationFluid==null||dissipationFluid.stats==null)continue;
                    if(net.totalHeatTransferCoefficient<=0)continue;
                    int inTemp = net.recipe.stats.inputTemperature;
                    int outTemp = net.recipe.stats.outputTemperature;
                    if(outTemp<shellTemp){
                        net.heatTransferRate = 0;
                        continue;
                    }
                    double a = inTemp-shellTemp;
                    double b = outTemp-shellTemp;
                    double deltaT;
                    if(useLmtd&&a!=b){
                        double absA = Math.abs(a);
                        double absB = Math.abs(b);
                        deltaT = (absA==0||absB==0)?0:(absA-absB)/Math.log(absA/absB);
                    }else{
                        deltaT = Math.abs((a+b)/2.0);
                    }
                    int pref = net.recipe.stats.preferredFlowDirection;
                    double p;
                    if(pref==0)p = Math.sqrt(net.tubeFlowX*net.tubeFlowX+net.tubeFlowZ*net.tubeFlowZ);
                    else if(pref>0)p = net.tubeFlowY;
                    else p = -net.tubeFlowY;
                    int s = p>0.5?1:(p>-0.5?0:-1);
                    double dirMult = Math.max(0.0, 1.0+net.recipe.stats.flowDirectionBonus*s);
                    net.deltaT = deltaT;
                    net.directionMultiplier = dirMult;
                    double fill = Math.max(0.0, Math.min(1.0, shellFillLevel));
                    net.heatTransferRate = deltaT*dirMult*fill*net.totalHeatTransferCoefficient;
                    double coolingReq = net.recipe.stats.coolingRequired;
                    if(coolingReq>0){
                        net.batchesPerTick = net.heatTransferRate/coolingReq;
                        int inAmt = firstAmount(net.recipe.getRecipeDefinition().inputs);
                        int outAmt = firstAmount(net.recipe.getRecipeDefinition().outputs);
                        net.inputRate = net.batchesPerTick*inAmt;
                        net.outputRate = net.batchesPerTick*outAmt;
                    }
                    totalCoolingRate += net.heatTransferRate;
                    totalInputRate += net.inputRate;
                    totalOutputRate += net.outputRate;
                }
                calcStats.finish();
                calcStep = 0;
                return false;
            default:
                throw new IllegalStateException("Invalid calculation step: "+(calcStep-1));
        }
    }
    private void computeNetworkFlow(TubeNetwork net){
        Map<BlockPos, Set<VecKey>> tubeDirs = new HashMap<>();
        Set<BlockPos> netTubeSet = new HashSet<>();
        for(Block t : net.tubes)netTubeSet.add(t.pos);
        for(Block inlet : net.inlets){
            // BFS from inlet through tubes in this network
            Map<BlockPos, Integer> dist = new HashMap<>();
            Map<BlockPos, List<BlockPos>> preds = new HashMap<>();
            Queue<BlockPos> queue = new ArrayDeque<>();
            for(int i = 0; i<6; i++){
                BlockPos tp = inlet.pos.offset(Block.indexToDirection(i));
                if(!netTubeSet.contains(tp))continue;
                Block tube = getBlock(tp);
                if(tube!=null&&tube.isFaceOpen(Block.oppositeIndex(i))){
                    dist.put(tp, 1);
                    preds.computeIfAbsent(tp, k -> new ArrayList<>()).add(inlet.pos);
                    queue.add(tp);
                }
            }
            while(!queue.isEmpty()){
                BlockPos curr = queue.poll();
                int d = dist.get(curr);
                Block curBlock = getBlock(curr);
                for(int i = 0; i<6; i++){
                    if(!curBlock.isFaceOpen(i))continue;
                    BlockPos np = curr.offset(Block.indexToDirection(i));
                    if(!netTubeSet.contains(np))continue;
                    Block nb = getBlock(np);
                    if(nb==null||!nb.isFaceOpen(Block.oppositeIndex(i)))continue;
                    Integer existing = dist.get(np);
                    if(existing==null){
                        dist.put(np, d+1);
                        preds.computeIfAbsent(np, k -> new ArrayList<>()).add(curr);
                        queue.add(np);
                    }else if(existing==d+1){
                        preds.get(np).add(curr);
                    }
                }
            }
            // For each reachable outlet, trace back all shortest paths
            for(Block outlet : net.outlets){
                int minDist = Integer.MAX_VALUE;
                List<BlockPos> exitTubes = new ArrayList<>();
                for(int i = 0; i<6; i++){
                    BlockPos tp = outlet.pos.offset(Block.indexToDirection(i));
                    if(!dist.containsKey(tp))continue;
                    Block tube = getBlock(tp);
                    if(tube!=null&&tube.isFaceOpen(Block.oppositeIndex(i))){
                        int d = dist.get(tp);
                        if(d<minDist){
                            minDist = d;
                            exitTubes.clear();
                            exitTubes.add(tp);
                        }else if(d==minDist){
                            exitTubes.add(tp);
                        }
                    }
                }
                if(exitTubes.isEmpty())continue;
                // Backtrack along shortest paths: track (curr, next) pairs to avoid exponential blowup
                Queue<BlockPos[]> backQ = new ArrayDeque<>();
                Set<String> seenEdges = new HashSet<>();
                for(BlockPos exit : exitTubes){
                    String key = exit.x+","+exit.y+","+exit.z+"->"+outlet.pos.x+","+outlet.pos.y+","+outlet.pos.z;
                    if(seenEdges.add(key))backQ.add(new BlockPos[]{exit, outlet.pos});
                }
                while(!backQ.isEmpty()){
                    BlockPos[] pair = backQ.poll();
                    BlockPos curr = pair[0];
                    BlockPos next = pair[1];
                    List<BlockPos> prevList = preds.get(curr);
                    if(prevList==null)continue;
                    for(BlockPos prev : prevList){
                        double dx = next.x-prev.x;
                        double dy = next.y-prev.y;
                        double dz = next.z-prev.z;
                        double len = Math.sqrt(dx*dx+dy*dy+dz*dz);
                        if(len>1e-6){
                            tubeDirs.computeIfAbsent(curr, k -> new HashSet<>()).add(new VecKey(dx/len, dy/len, dz/len));
                        }else{
                            tubeDirs.computeIfAbsent(curr, k -> new HashSet<>()).add(new VecKey(0, 0, 0));
                        }
                        if(netTubeSet.contains(prev)){
                            String key = prev.x+","+prev.y+","+prev.z+"->"+curr.x+","+curr.y+","+curr.z;
                            if(seenEdges.add(key))backQ.add(new BlockPos[]{prev, curr});
                        }
                    }
                }
            }
        }
        double sumX = 0, sumY = 0, sumZ = 0;
        for(Block t : net.tubes){
            Set<VecKey> dirs = tubeDirs.get(t.pos);
            if(dirs==null||dirs.isEmpty())continue;
            double sx = 0, sy = 0, sz = 0;
            for(VecKey v : dirs){
                sx += v.x;
                sy += v.y;
                sz += v.z;
            }
            double len = Math.sqrt(sx*sx+sy*sy+sz*sz);
            if(len>1e-4){
                t.flowX = sx/len;
                t.flowY = sy/len;
                t.flowZ = sz/len;
            }else{
                t.flowX = t.flowY = t.flowZ = 0;
            }
            t.hasFlow = true;
            t.useful = true;
            net.usefulTubeCount++;
            net.totalHeatTransferCoefficient += t.template.tube.heatTransferCoefficient;
            sumX += t.flowX;
            sumY += t.flowY;
            sumZ += t.flowZ;
        }
        if(net.usefulTubeCount>0){
            net.tubeFlowX = sumX/net.usefulTubeCount;
            net.tubeFlowY = sumY/net.usefulTubeCount;
            net.tubeFlowZ = sumZ/net.usefulTubeCount;
        }
    }
    private static int firstAmount(Set<NCPFElementStack> stacks){
        for(NCPFElementStack stack : stacks){
            if(stack.amount>0)return stack.amount;
        }
        return 0;
    }
    private void addError(String error){
        structureValid = false;
        if(!errors.contains(error))errors.add(error);
    }
    private OverhaulCondenserSettingsModule getSettings(){
        OverhaulCondenserSettingsModule settings = getSpecificConfiguration()==null?null:getSpecificConfiguration().settings;
        return settings==null?DEFAULT_SETTINGS:settings;
    }
    private void setValid(Block block, boolean valid, boolean addDecals){
        block.valid = valid;
        if(addDecals)decals.enqueue(valid?new BlockValidDecal(block.pos):new BlockInvalidDecal(block.pos));
    }
    @Override
    public void clearData(List<Block> blocks){
        super.clearData(blocks);
        networks.clear();
        numControllers = missingCasings = totalTubes = totalUsefulTubes = 0;
        shellInletCount = shellOutletCount = 0;
        shellCapacity = 0;
        totalCoolingRate = totalInputRate = totalOutputRate = 0;
        structureValid = false;
        errors.clear();
    }
    @Override
    public FormattedText getTooltip(boolean full){
        FormattedText text = new FormattedText();
        for(String error : errors)text.addText(error+"\n", Core.theme.getTooltipInvalidTextColor());
        StringBuilder sb = new StringBuilder();
        sb.append("Dissipation Fluid: ").append(dissipationFluid==null?"None":dissipationFluid.getDisplayName());
        if(dissipationFluid!=null&&dissipationFluid.stats!=null){
            sb.append(" (").append(dissipationFluid.stats.temperature).append(" K)");
        }
        sb.append("\nTotal Cooling Rate: ").append(fmt(totalCoolingRate)).append(" H/t");
        sb.append("\nTotal Throughput: ").append(fmt(totalInputRate)).append(" -> ").append(fmt(totalOutputRate)).append(" mB/t");
        double usefulPct = totalTubes>0?(double)totalUsefulTubes/totalTubes:0;
        sb.append("\nUseful Tubes: ").append(totalUsefulTubes).append("/").append(totalTubes)
          .append(" (").append(MathUtil.percent(usefulPct, 1)).append(")");
        if(full&&!networks.isEmpty()){
            // Group identical tube networks like clusters ("2 similar networks")
            Map<String, Integer> groupCounts = new LinkedHashMap<>();
            Map<String, TubeNetwork> groupSamples = new LinkedHashMap<>();
            for(TubeNetwork net : networks){
                if(!net.valid||net.recipe==null)continue;
                String key = formatRecipeName(net.recipe)+"|"
                        +MathUtil.round(net.totalHeatTransferCoefficient, 2)+"|"
                        +MathUtil.round(net.deltaT, 2)+"|"
                        +MathUtil.round(net.directionMultiplier, 3)+"|"
                        +net.usefulTubeCount+"/"+net.tubes.size();
                groupCounts.put(key, groupCounts.getOrDefault(key, 0)+1);
                groupSamples.putIfAbsent(key, net);
            }
            if(!groupCounts.isEmpty()){
                sb.append("\n");
                for(Map.Entry<String, Integer> entry : groupCounts.entrySet()){
                    int count = entry.getValue();
                    TubeNetwork net = groupSamples.get(entry.getKey());
                    double netPct = net.tubes.isEmpty()?0:(double)net.usefulTubeCount/net.tubes.size();
                    sb.append("\n");
                    if(count>1)sb.append(count).append(" similar networks:\n");
                    sb.append(formatRecipeName(net.recipe))
                      .append(" (").append(fmt(net.inputRate)).append(" -> ")
                      .append(fmt(net.outputRate)).append(" mB/t)");
                    sb.append("\nHeat Transfer: ").append(fmt(net.totalHeatTransferCoefficient)).append(" H/K/t");
                    sb.append("\nMean Temp Diff: ").append(fmt(net.deltaT)).append(" K");
                    if(Math.abs(net.directionMultiplier-1.0)>1e-4){
                        sb.append("\nFlow Mult: ").append(MathUtil.round(net.directionMultiplier, 2)).append("x");
                    }
                    sb.append("\nCooling Rate: ").append(fmt(net.heatTransferRate)).append(" H/t");
                    sb.append("\nUseful Tubes: ").append(net.usefulTubeCount).append("/").append(net.tubes.size())
                      .append(" (").append(MathUtil.percent(netPct, 1)).append(")");
                }
            }
        }
        sb.append(getModuleTooltip());
        text.addText(sb.toString(), Core.theme.getTooltipTextColor());
        return text;
    }
    private String formatRecipeName(CondenserRecipe recipe){
        if(recipe==null)return "No Recipe";
        String name = recipe.getDisplayName();
        if(name!=null&&name.contains("->"))return name;
        if(recipe.getRecipeDefinition()!=null&&!recipe.getRecipeDefinition().outputs.isEmpty()){
            NCPFElementStack out = recipe.getRecipeDefinition().outputs.iterator().next();
            if(out!=null&&out.definition!=null){
                String outName = null;
                OverhaulCondenserConfiguration conf = getSpecificConfiguration();
                if(conf!=null){
                    GlobalElementsModule global = conf.getModule(GlobalElementsModule::new);
                    if(global!=null){
                        for(NCPFElement el : global.elements){
                            if(el.definition!=null&&el.definition.matches(out.definition)){
                                outName = el.getDisplayName();
                                break;
                            }
                        }
                    }
                }
                if(outName==null||outName.isEmpty())outName = out.definition.toString();
                return (name==null?"":name)+" -> "+outName;
            }
        }
        return name==null?"":name;
    }
    private static String fmt(double v){
        double r = Math.round(v*10.0)/10.0;
        if(Math.abs(r-Math.rint(r))<1e-9)return Long.toString((long)Math.rint(r));
        return Double.toString(r);
    }
    @Override
    public boolean validate(){
        return false;
    }
    @Override
    public OverhaulCondenser blankCopy(){
        return new OverhaulCondenser(configuration, getInternalWidth(), getInternalHeight(), getInternalDepth(), dissipationFluid);
    }
    @Override
    public OverhaulCondenser doCopy(){
        OverhaulCondenser copy = blankCopy();
        forEachPosition((pos) -> {
            Block b = getBlock(pos);
            if(b!=null)copy.setBlockExact(pos, (Block)b.copy());
        });
        copy.numControllers = numControllers;
        copy.missingCasings = missingCasings;
        copy.totalTubes = totalTubes;
        copy.totalUsefulTubes = totalUsefulTubes;
        copy.shellInletCount = shellInletCount;
        copy.shellOutletCount = shellOutletCount;
        copy.shellCapacity = shellCapacity;
        copy.totalCoolingRate = totalCoolingRate;
        copy.totalInputRate = totalInputRate;
        copy.totalOutputRate = totalOutputRate;
        copy.structureValid = structureValid;
        copy.errors.addAll(errors);
        return copy;
    }
    @Override
    public String getGeneralName(){
        return "Condenser";
    }
    @Override
    protected boolean isCompatible(Multiblock<Block> other){
        return ((OverhaulCondenser)other).dissipationFluid==dissipationFluid;
    }
    @Override
    public OverhaulCondenserConfiguration getSpecificConfiguration(){
        NCPFConfigurationContainer conf = getConfiguration();
        if(conf==null)return null;
        return conf.getConfiguration(OverhaulCondenserConfiguration::new);
    }
    @Override
    protected void getExtraParts(ArrayList<PartCount> parts){
    }
    @Override
    public String getDescriptionTooltip(){
        return "Overhaul Condensers are Multiblock Condensers in NuclearCraft: Overhauled\nThey condense exhaust and low-quality steam back into condensate water.";
    }
    @Override
    public void getSuggestors(ArrayList<Suggestor> suggestors){
    }
    @Override
    public String getPreviewTexture(){
        return "multiblocks/overhaul_condenser";
    }
    @Override
    public boolean supportsGeneration(){
        return true;
    }
    @Override
    public LiteOverhaulCondenser compile(){
        LiteOverhaulCondenser condenser = new LiteOverhaulCondenser(CompiledOverhaulCondenserConfiguration.compile(getSpecificConfiguration()));
        condenser.importAndConvert(this);
        return condenser;
    }
    @Override
    public OverhaulCondenserDesign convertToDesign(){
        OverhaulCondenserDesign design = new OverhaulCondenserDesign(Core.project, x, y, z);
        forEachPosition((pos) -> {
            Block block = getBlock(pos);
            if(block==null)return;
            design.design[pos.x][pos.y][pos.z] = block.template;
            design.recipes[pos.x][pos.y][pos.z] = block.recipe;
            if(block.isTube()){
                design.tubeSettings[pos.x][pos.y][pos.z] = Arrays.copyOf(block.tubeSettings, 6);
            }
        });
        design.dissipationFluid = dissipationFluid;
        return design;
    }
    @Override
    public NCPFElement[] getMultiblockRecipes(){
        return new NCPFElement[]{dissipationFluid};
    }
    @Override
    public void setMultiblockRecipe(int recipeType, NCPFElement recipe){
        this.dissipationFluid = (DissipationFluid)recipe;
    }
    public static class TubeNetwork{
        public final int id;
        public final List<Block> tubes = new ArrayList<>();
        public final List<Block> inlets = new ArrayList<>();
        public final List<Block> outlets = new ArrayList<>();
        public CondenserRecipe recipe;
        public boolean valid;
        public int usefulTubeCount;
        public double totalHeatTransferCoefficient;
        public double tubeFlowX, tubeFlowY, tubeFlowZ;
        public double deltaT;
        public double directionMultiplier;
        public double heatTransferRate;
        public double batchesPerTick;
        public double inputRate;
        public double outputRate;
        public int inputCapacity;
        public int outputCapacity;
        public TubeNetwork(int id){
            this.id = id;
        }
    }
    private static final class VecKey{
        final double x, y, z;
        final int kx, ky, kz;
        VecKey(double x, double y, double z){
            this.x = x;
            this.y = y;
            this.z = z;
            this.kx = (int)Math.round(x*10000);
            this.ky = (int)Math.round(y*10000);
            this.kz = (int)Math.round(z*10000);
        }
        @Override
        public boolean equals(Object o){
            if(!(o instanceof VecKey))return false;
            VecKey v = (VecKey)o;
            return kx==v.kx&&ky==v.ky&&kz==v.kz;
        }
        @Override
        public int hashCode(){
            return (kx*31+ky)*31+kz;
        }
    }
}
