package net.ncplanner.plannerator.planner.graph;
import com.thizthizzydizzy.dizzyengine.graphics.image.Image;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.ncplanner.plannerator.multiblock.Multiblock;
import net.ncplanner.plannerator.ncpf.NCPFElement;
import net.ncplanner.plannerator.ncpf.NCPFElementStack;
import net.ncplanner.plannerator.ncpf.element.NCPFElementDefinition;
import net.ncplanner.plannerator.ncpf.module.NCPFMachineRecipesModule;
import net.ncplanner.plannerator.planner.Core;
import net.ncplanner.plannerator.planner.Task;
/**
 * Manages built-in {@link GraphSuggestor}s for {@link ProcessingGraph}.
 * Scopes suggestions to the currently selected node, falling back to the whole graph when unselected.
 */
public class GraphSuggestorManager{
    public final List<GraphSuggestor> suggestors = new ArrayList<>();
    public GraphSuggestorManager(){
        suggestors.add(new AddLinksSuggestor());
        suggestors.add(new AddMachinesSuggestor());
        suggestors.add(new MachineUpgradesSuggestor());
        suggestors.add(new AddRawInputsSuggestor());
    }
    public boolean hasActiveSuggestor(){
        for(GraphSuggestor s : suggestors){
            if(s.active)return true;
        }
        return false;
    }
    public List<GraphSuggestion> generate(ProcessingGraph graph, GraphNode selectedNode){
        List<GraphSuggestion> out = new ArrayList<>();
        if(graph==null||graph.nodes.isEmpty()||!hasActiveSuggestor())return out;
        List<GraphNode> scope = (selectedNode!=null&&graph.nodes.contains(selectedNode))
                ?Collections.singletonList(selectedNode)
                :new ArrayList<>(graph.nodes);
        for(GraphSuggestor s : suggestors){
            if(s.active){
                s.generateSuggestions(graph, scope, out::add, null, () -> false);
            }
        }
        Collections.sort(out);
        if(out.size()>40){
            return new ArrayList<>(out.subList(0, 40));
        }
        return out;
    }
    public List<GraphNode> resolveScope(ProcessingGraph graph, GraphNode selectedNode){
        if(graph==null||graph.nodes.isEmpty())return Collections.emptyList();
        return (selectedNode!=null&&graph.nodes.contains(selectedNode))
                ?Collections.singletonList(selectedNode)
                :new ArrayList<>(graph.nodes);
    }
    private static boolean hasIncomingFromInputNode(ProcessingGraph graph, GraphNode node, String portId){
        for(GraphLink l : graph.links){
            if(l.targetNode==node&&l.targetPortId.equals(portId)&&l.sourceNode instanceof InputGraphNode){
                return true;
            }
        }
        return false;
    }
    private static boolean hasLinkBetween(ProcessingGraph graph, GraphNode src, String srcPortId, GraphNode dst, String dstPortId){
        for(GraphLink l : graph.links){
            if(l.sourceNode==src&&l.sourcePortId.equals(srcPortId)&&l.targetNode==dst&&l.targetPortId.equals(dstPortId)){
                return true;
            }
        }
        return false;
    }
    private static double getPortDeficit(GraphNode node, NodePort inPort){
        double target = inPort.demandedRate>1e-12?inPort.demandedRate:inPort.rate;
        if(inPort.status==NodePort.Status.UNLINKED){
            return Math.max(0, target);
        }
        if(inPort.status==NodePort.Status.UNDERFED||inPort.status==NodePort.Status.BOTTLENECKED){
            return Math.max(0, target-inPort.actualRate);
        }
        return 0;
    }
    private static float[] findFreePositionLeftOf(ProcessingGraph graph, GraphNode targetNode, float newW, float newH){
        float x = GraphNode.snapToGrid(targetNode.x-newW-GraphNode.GRID_SIZE*4);
        float y = GraphNode.snapToGrid(targetNode.y);
        for(int tries = 0; tries<12; tries++){
            boolean overlaps = false;
            for(GraphNode n : graph.nodes){
                if(x<n.x+n.width+GraphNode.GRID_SIZE&&x+newW+GraphNode.GRID_SIZE>n.x
                        &&y<n.y+n.height+GraphNode.GRID_SIZE&&y+newH+GraphNode.GRID_SIZE>n.y){
                    overlaps = true;
                    break;
                }
            }
            if(!overlaps)break;
            y = GraphNode.snapToGrid(y+newH+GraphNode.GRID_SIZE*2);
        }
        return new float[]{x, y};
    }
    /**
     * Collects all output resources produced by {@code startNode} and anything downstream of it,
     * used to suppress trivial reversal / packaging recipe loops (e.g. Block -> Ingot -> Block).
     */
    private static List<NCPFElementDefinition> collectDownstreamResources(ProcessingGraph graph, GraphNode startNode){
        List<NCPFElementDefinition> res = new ArrayList<>();
        Set<GraphNode> visited = new HashSet<>();
        ArrayDeque<GraphNode> q = new ArrayDeque<>();
        q.add(startNode);
        visited.add(startNode);
        while(!q.isEmpty()){
            GraphNode curr = q.poll();
            for(NodePort p : curr.outputPorts){
                if(p.resource!=null&&!"RF/t".equals(p.unit))res.add(p.resource);
            }
            for(GraphLink l : graph.links){
                if(l.sourceNode==curr&&l.targetNode!=null&&visited.add(l.targetNode)){
                    q.add(l.targetNode);
                }
            }
        }
        return res;
    }
    private static boolean hasGraphSurplusFor(ProcessingGraph graph, NCPFElementDefinition def){
        if(def==null)return false;
        for(GraphNode n : graph.nodes){
            for(NodePort p : n.outputPorts){
                if(p.connectable&&!"RF/t".equals(p.unit)&&p.actualRate-p.usedRate>1e-9&&NodePort.resourcesMatch(p.resource, def)){
                    return true;
                }
            }
        }
        return false;
    }
    // 1. Add Links
    private static class AddLinksSuggestor extends GraphSuggestor{
        AddLinksSuggestor(){
            super("Add Links", "Connect unsatisfied inputs to existing matching outputs in the graph");
        }
        @Override
        public void generateSuggestions(ProcessingGraph graph, List<GraphNode> scopedNodes, Consumer<GraphSuggestion> acceptor, Task task, BooleanSupplier cancelled){
            int total = Math.max(1, scopedNodes.size());
            for(int ni = 0; ni<scopedNodes.size(); ni++){
                if(cancelled.getAsBoolean())return;
                GraphNode dst = scopedNodes.get(ni);
                for(NodePort inPort : dst.inputPorts){
                    if(!inPort.connectable)continue;
                    double deficit = getPortDeficit(dst, inPort);
                    if(deficit<=1e-12&&inPort.status!=NodePort.Status.UNLINKED)continue;
                    for(GraphNode src : graph.nodes){
                        if(src==dst)continue;
                        for(NodePort outPort : src.outputPorts){
                            if(!outPort.canConnectTo(inPort))continue;
                            if(hasLinkBetween(graph, src, outPort.id, dst, inPort.id))continue;
                            double available = outPort.actualRate-outPort.usedRate;
                            // Skip multiblock outputs that have zero spare capacity; machines & inputs can be scaled up
                            if(src instanceof MultiblockGraphNode&&available<=1e-9)continue;
                            int prio = available>1e-9?102:98;
                            String title = "Link "+src.getTitle()+" -> "+dst.getTitle();
                            String sub = available>1e-9
                                    ?(outPort.displayName+" (+"+outPort.formatRateWithUnit(available)+" available)")
                                    :(outPort.displayName+" (reuse existing)");
                            String tip = "Connect "+outPort.displayName+" from "+src.getTitle()+" to "+dst.getTitle();
                            GraphSuggestion s = new GraphSuggestion(title, sub, tip, outPort.texture!=null?outPort.texture:src.getIcon(), prio, (g) -> {
                                g.addLink(src, outPort.id, dst, inPort.id);
                            });
                            s.highlightedNodes.add(src);
                            s.highlightedNodes.add(dst);
                            acceptor.accept(s);
                        }
                    }
                }
                if(task!=null)task.progress = (double)(ni+1)/total;
            }
            if(task!=null)task.finish();
        }
    }
    // 2. Machine Upgrades
    private static class MachineUpgradesSuggestor extends GraphSuggestor{
        MachineUpgradesSuggestor(){
            super("Machine Upgrades", "Adjust machine upgrades (preferring upgrades over extra machines) or input rates to match demand");
        }
        @Override
        public void generateSuggestions(ProcessingGraph graph, List<GraphNode> scopedNodes, Consumer<GraphSuggestion> acceptor, Task task, BooleanSupplier cancelled){
            int total = Math.max(1, scopedNodes.size());
            for(int ni = 0; ni<scopedNodes.size(); ni++){
                if(cancelled.getAsBoolean())return;
                GraphNode n = scopedNodes.get(ni);
                if(n instanceof MachineGraphNode){
                    MachineGraphNode m = (MachineGraphNode)n;
                    if(MachineGraphNode.getRecipeTime(m.recipe)<=0){
                        if(task!=null)task.progress = (double)(ni+1)/total;
                        continue;
                    }
                    double reqCrafts = m.getDemandedCraftsPerTick();
                    if(reqCrafts<=1e-12){
                        if(task!=null)task.progress = (double)(ni+1)/total;
                        continue;
                    }
                    MachineGraphNode.MachineSizing opt = m.computeOptimalSizing(reqCrafts);
                    if(!opt.matches(m)){
                        String verb = m.supportsUpgrades()?"Upgrade ":"Scale ";
                        String title = verb+m.getMachineDisplayName()+" -> "+opt.describe(m.supportsUpgrades());
                        String sub = m.getSubtitle();
                        String tip = "Set "+m.getMachineDisplayName()+" ("+m.getSubtitle()+") to "+opt.describe(m.supportsUpgrades())+" to match downstream demand";
                        GraphSuggestion s = new GraphSuggestion(title, sub, tip, m.getIcon(), 90, (g) -> {
                            m.machineCount = opt.machineCount;
                            m.speedUpgrades = opt.speedUpgrades;
                            m.energyUpgrades = opt.energyUpgrades;
                            g.evaluate();
                        });
                        s.highlightedNodes.add(m);
                        acceptor.accept(s);
                    }
                }else if(n instanceof InputGraphNode){
                    InputGraphNode inNode = (InputGraphNode)n;
                    NodePort p = inNode.getOutputPort(InputGraphNode.PORT_ID);
                    if(p!=null&&p.demandedRate>1e-12){
                        double tol = Math.max(1e-9, p.demandedRate*1e-3);
                        if(Math.abs(p.rate-p.demandedRate)>tol){
                            double req = p.demandedRate;
                            String rStr = "RF/t".equals(inNode.unit)?(RateUnit.formatNum(req)+" RF/t"):inNode.rateUnit.formatAmount(inNode.rateUnit.fromPerTick(req), inNode.unit);
                            String title = "Set "+inNode.getTitle()+" -> "+rStr;
                            String sub = "Matches downstream demand";
                            GraphSuggestion s = new GraphSuggestion(title, sub, title, inNode.getIcon(), 88, (g) -> {
                                inNode.setSupplyRatePerTick(req);
                                g.evaluate();
                            });
                            s.highlightedNodes.add(inNode);
                            acceptor.accept(s);
                        }
                    }
                }
                if(task!=null)task.progress = (double)(ni+1)/total;
            }
            if(task!=null)task.finish();
        }
    }
    // 3. Add Machines (1-hop direct recipe / multiblock lookup with anti-loop filtering)
    private static class AddMachinesSuggestor extends GraphSuggestor{
        AddMachinesSuggestor(){
            super("Add Machines", "Suggests machines or multiblocks to produce missing inputs");
        }
        @Override
        public void generateSuggestions(ProcessingGraph graph, List<GraphNode> scopedNodes, Consumer<GraphSuggestion> acceptor, Task task, BooleanSupplier cancelled){
            NCPFMachineRecipesModule mr = Core.project!=null?Core.project.getMachineRecipes():null;
            int totalPorts = 0;
            for(GraphNode dst : scopedNodes){
                for(NodePort inPort : dst.inputPorts){
                    if(inPort.connectable&&getPortDeficit(dst, inPort)>1e-12&&!hasIncomingFromInputNode(graph, dst, inPort.id))totalPorts++;
                }
            }
            if(totalPorts==0){
                if(task!=null)task.finish();
                return;
            }
            int donePorts = 0;
            for(GraphNode dst : scopedNodes){
                if(cancelled.getAsBoolean())return;
                List<NCPFElementDefinition> downstreamRes = collectDownstreamResources(graph, dst);
                for(NodePort inPort : dst.inputPorts){
                    if(cancelled.getAsBoolean())return;
                    if(!inPort.connectable)continue;
                    double deficit = getPortDeficit(dst, inPort);
                    if(deficit<=1e-12)continue;
                    // If user explicitly wired an InputGraphNode to this port, don't suggest expanding past it
                    if(hasIncomingFromInputNode(graph, dst, inPort.id))continue;
                    // Check unplaced multiblocks from Core.multiblocks
                    if(Core.multiblocks!=null){
                        for(Multiblock mb : Core.multiblocks){
                            if(graph.findNode(mb)!=null)continue;
                            MultiblockGraphNode probe = new MultiblockGraphNode(mb);
                            probe.refreshPorts();
                            for(NodePort outPort : probe.outputPorts){
                                if(outPort.canConnectTo(inPort)&&outPort.rate>1e-12){
                                    String title = "Add "+probe.getTitle()+" -> "+dst.getTitle();
                                    String sub = "Provides "+outPort.formatRateWithUnit(outPort.rate);
                                    float[] pos = findFreePositionLeftOf(graph, dst, GraphNode.GRID_SIZE*14, GraphNode.GRID_SIZE*8);
                                    GraphSuggestion s = new GraphSuggestion(title, sub, "Place multiblock "+probe.getTitle()+" and connect "+outPort.displayName, null, 78, (g) -> {
                                        MultiblockGraphNode added = g.addMultiblock(mb);
                                        added.x = pos[0];
                                        added.y = pos[1];
                                        g.addLink(added, outPort.id, dst, inPort.id);
                                    });
                                    s.highlightedNodes.add(dst);
                                    s.hasGhostPreview = true;
                                    s.previewTargetNode = dst;
                                    s.previewTargetPortId = inPort.id;
                                    s.previewGhostTitle = probe.getTitle();
                                    s.previewGhostX = pos[0];
                                    s.previewGhostY = pos[1];
                                    acceptor.accept(s);
                                    break;
                                }
                            }
                        }
                    }
                    if("RF/t".equals(inPort.unit)||mr==null||mr.machines.isEmpty()){
                        donePorts++;
                        if(task!=null)task.progress = (double)donePorts/totalPorts;
                        continue;
                    }
                    // Find matching machine recipes
                    List<RecipeCandidate> candidates = new ArrayList<>();
                    int totalMachines = Math.max(1, mr.machines.size());
                    int mDone = 0;
                    for(Map.Entry<String, NCPFMachineRecipesModule.MachineEntry> entry : mr.machines.entrySet()){
                        if(cancelled.getAsBoolean())return;
                        String machineId = entry.getKey();
                        NCPFMachineRecipesModule.MachineEntry mEntry = entry.getValue();
                        List<NCPFElement> effRecipes = mr.getEffectiveRecipes(machineId);
                        for(int rIdx = 0; rIdx<effRecipes.size(); rIdx++){
                            NCPFElement recipe = effRecipes.get(rIdx);
                            List<NCPFElementStack> outs = MachineGraphNode.getRecipeOutputs(recipe);
                            int matchOutIdx = -1;
                            int matchOutAmt = 0;
                            for(int oi = 0; oi<outs.size(); oi++){
                                NCPFElementStack st = outs.get(oi);
                                if(st!=null&&st.definition!=null&&st.amount>0
                                        &&MachineGraphNode.getUnitFor(st.definition).equals(inPort.unit)
                                        &&NodePort.resourcesMatch(st.definition, inPort.resource)){
                                    matchOutIdx = oi;
                                    matchOutAmt = st.amount;
                                    break;
                                }
                            }
                            if(matchOutIdx<0)continue;
                            List<NCPFElementStack> ins = MachineGraphNode.getRecipeInputs(recipe);
                            // Anti-loop check: skip trivial reversal recipes whose input is already downstream of dst
                            boolean isReversal = false;
                            int surplusMatches = 0;
                            for(NCPFElementStack inStack : ins){
                                if(inStack==null||inStack.definition==null)continue;
                                for(NCPFElementDefinition down : downstreamRes){
                                    if(NodePort.resourcesMatch(inStack.definition, down)){
                                        isReversal = true;
                                        break;
                                    }
                                }
                                if(hasGraphSurplusFor(graph, inStack.definition)){
                                    surplusMatches++;
                                }
                            }
                            if(isReversal&&ins.size()<=1)continue;
                            int score = 70;
                            if(isReversal)score -= 30;
                            score += surplusMatches*12;
                            if(machineId.startsWith("nuclearcraft:"))score += 4;
                            if(MachineGraphNode.getRecipeTime(recipe)<=0)score -= 2; // slight preference for machine over instant unpack
                            score -= Math.min(6, ins.size());
                            candidates.add(new RecipeCandidate(machineId, rIdx, recipe, mEntry.getDisplayName(machineId), mEntry.getTexture(), matchOutIdx, matchOutAmt, score));
                        }
                        mDone++;
                        if(task!=null)task.progress = (donePorts+(double)mDone/totalMachines)/totalPorts;
                    }
                    candidates.sort((a, b) -> Integer.compare(b.score, a.score));
                    int limit = Math.min(candidates.size(), scopedNodes.size()==1?8:3);
                    for(int c = 0; c<limit; c++){
                        RecipeCandidate rc = candidates.get(c);
                        MachineGraphNode probe = new MachineGraphNode(rc.machineId, rc.recipeIndex, rc.recipe);
                        double reqCrafts = deficit/Math.max(1, rc.outAmount);
                        MachineGraphNode.MachineSizing sizing = probe.computeOptimalSizing(reqCrafts);
                        boolean timed = MachineGraphNode.getRecipeTime(rc.recipe)>0;
                        String countPrefix = (timed&&sizing.machineCount>1)?(sizing.machineCount+"x "):"";
                        String title = "Add "+countPrefix+rc.machineName;
                        String sub = MachineGraphNode.getRecipeDisplayName(rc.recipe);
                        String tip = title+" ("+sub+") and link to "+dst.getTitle();
                        float[] pos = findFreePositionLeftOf(graph, dst, GraphNode.GRID_SIZE*14, GraphNode.GRID_SIZE*8);
                        GraphSuggestion s = new GraphSuggestion(title, sub, tip, rc.icon!=null?rc.icon:inPort.texture, rc.score, (g) -> {
                            MachineGraphNode added = g.addMachine(rc.machineId, rc.recipeIndex, rc.recipe);
                            added.machineCount = sizing.machineCount;
                            added.speedUpgrades = sizing.speedUpgrades;
                            added.energyUpgrades = sizing.energyUpgrades;
                            added.refreshPorts();
                            added.updateLayoutSize();
                            added.x = pos[0];
                            added.y = pos[1];
                            if(rc.outIndex>=0&&rc.outIndex<added.outputPorts.size()){
                                g.addLink(added, added.outputPorts.get(rc.outIndex).id, dst, inPort.id);
                            }else{
                                g.evaluate();
                            }
                        });
                        s.highlightedNodes.add(dst);
                        s.hasGhostPreview = true;
                        s.previewTargetNode = dst;
                        s.previewTargetPortId = inPort.id;
                        s.previewGhostTitle = countPrefix+rc.machineName;
                        s.previewGhostX = pos[0];
                        s.previewGhostY = pos[1];
                        acceptor.accept(s);
                    }
                    donePorts++;
                    if(task!=null)task.progress = (double)donePorts/totalPorts;
                }
            }
            if(task!=null)task.finish();
        }
    }
    private static class RecipeCandidate{
        final String machineId;
        final int recipeIndex;
        final NCPFElement recipe;
        final String machineName;
        final Image icon;
        final int outIndex;
        final int outAmount;
        final int score;
        RecipeCandidate(String machineId, int recipeIndex, NCPFElement recipe, String machineName, Image icon, int outIndex, int outAmount, int score){
            this.machineId = machineId;
            this.recipeIndex = recipeIndex;
            this.recipe = recipe;
            this.machineName = machineName;
            this.icon = icon;
            this.outIndex = outIndex;
            this.outAmount = outAmount;
            this.score = score;
        }
    }
    // 4. Add Raw Inputs
    private static class AddRawInputsSuggestor extends GraphSuggestor{
        AddRawInputsSuggestor(){
            super("Add Raw Inputs", "Attach a fixed-rate Input node to an unlinked port to cap supply or stop upstream expansion");
        }
        @Override
        public void generateSuggestions(ProcessingGraph graph, List<GraphNode> scopedNodes, Consumer<GraphSuggestion> acceptor, Task task, BooleanSupplier cancelled){
            int total = Math.max(1, scopedNodes.size());
            for(int ni = 0; ni<scopedNodes.size(); ni++){
                if(cancelled.getAsBoolean())return;
                GraphNode dst = scopedNodes.get(ni);
                if(dst instanceof TargetGraphNode){
                    if(task!=null)task.progress = (double)(ni+1)/total;
                    continue;
                }
                for(NodePort inPort : dst.inputPorts){
                    if(!inPort.connectable||inPort.status!=NodePort.Status.UNLINKED)continue;
                    double ratePerTick = inPort.demandedRate>1e-12?inPort.demandedRate:inPort.rate;
                    if(ratePerTick<=1e-12)continue;
                    RateUnit ru = RateUnit.defaultForUnit(inPort.unit);
                    double displayAmt = "RF/t".equals(inPort.unit)?ratePerTick:ru.fromPerTick(ratePerTick);
                    String rateStr = "RF/t".equals(inPort.unit)?(RateUnit.formatNum(displayAmt)+" RF/t"):ru.formatAmount(displayAmt, inPort.unit);
                    String title = "Raw Input: "+inPort.displayName;
                    String sub = rateStr+" -> "+dst.getTitle();
                    String tip = "Add a fixed Input node supplying "+rateStr+" of "+inPort.displayName+" to "+dst.getTitle();
                    float[] pos = findFreePositionLeftOf(graph, dst, GraphNode.GRID_SIZE*14, GraphNode.GRID_SIZE*5);
                    GraphSuggestion s = new GraphSuggestion(title, sub, tip, inPort.texture, 40, (g) -> {
                        InputGraphNode added = g.addInput(inPort.resource, inPort.displayName, inPort.unit, displayAmt, ru);
                        added.x = pos[0];
                        added.y = pos[1];
                        g.addLink(added, InputGraphNode.PORT_ID, dst, inPort.id);
                    });
                    s.highlightedNodes.add(dst);
                    s.hasGhostPreview = true;
                    s.previewTargetNode = dst;
                    s.previewTargetPortId = inPort.id;
                    s.previewGhostTitle = "Input: "+inPort.displayName;
                    s.previewGhostX = pos[0];
                    s.previewGhostY = pos[1];
                    acceptor.accept(s);
                }
                if(task!=null)task.progress = (double)(ni+1)/total;
            }
            if(task!=null)task.finish();
        }
    }
}
