package net.ncplanner.plannerator.planner.graph;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.ncplanner.plannerator.multiblock.Multiblock;
import net.ncplanner.plannerator.multiblock.overhaul.turbine.OverhaulTurbine;
import net.ncplanner.plannerator.ncpf.NCPFElement;
import net.ncplanner.plannerator.ncpf.element.NCPFElementDefinition;
public class ProcessingGraph{
    public final List<GraphNode> nodes = new ArrayList<>();
    public final List<GraphLink> links = new ArrayList<>();
    private final GraphEvaluator evaluator = new GraphEvaluator();
    public void clear(){
        nodes.clear();
        links.clear();
    }
    public MultiblockGraphNode findNode(Multiblock multiblock){
        for(GraphNode node : nodes){
            if(node instanceof MultiblockGraphNode&&((MultiblockGraphNode)node).multiblock==multiblock){
                return (MultiblockGraphNode)node;
            }
        }
        return null;
    }
    public GraphNode findNodeById(String id){
        for(GraphNode node : nodes){
            if(node.id.equals(id))return node;
        }
        return null;
    }
    public MultiblockGraphNode addMultiblock(Multiblock multiblock){
        MultiblockGraphNode existing = findNode(multiblock);
        if(existing!=null)return existing;
        MultiblockGraphNode node = new MultiblockGraphNode(multiblock);
        node.refreshPorts();
        node.updateLayoutSize();
        // Place neatly to the right of existing nodes on the grid
        float maxX = GraphNode.GRID_SIZE*2;
        for(GraphNode n : nodes){
            maxX = Math.max(maxX, n.x+n.width+GraphNode.GRID_SIZE*4);
        }
        node.x = GraphNode.snapToGrid(maxX);
        node.y = GraphNode.GRID_SIZE*3;
        nodes.add(node);
        evaluate();
        return node;
    }
    public MachineGraphNode addMachine(String machineId, int recipeIndex, NCPFElement recipe){
        MachineGraphNode node = new MachineGraphNode(machineId, recipeIndex, recipe);
        node.refreshPorts();
        node.updateLayoutSize();
        float maxX = GraphNode.GRID_SIZE*2;
        for(GraphNode n : nodes){
            maxX = Math.max(maxX, n.x+n.width+GraphNode.GRID_SIZE*4);
        }
        node.x = GraphNode.snapToGrid(maxX);
        node.y = GraphNode.snapToGrid(GraphNode.GRID_SIZE*3);
        nodes.add(node);
        evaluate();
        return node;
    }
    public TargetGraphNode addTarget(NCPFElementDefinition resource, String displayName, String unit, double amount, RateUnit rateUnit){
        TargetGraphNode node = new TargetGraphNode(resource, displayName, unit, amount, rateUnit);
        node.refreshPorts();
        node.updateLayoutSize();
        float maxX = GraphNode.GRID_SIZE*2;
        for(GraphNode n : nodes){
            maxX = Math.max(maxX, n.x+n.width+GraphNode.GRID_SIZE*4);
        }
        node.x = GraphNode.snapToGrid(maxX);
        node.y = GraphNode.snapToGrid(GraphNode.GRID_SIZE*3);
        nodes.add(node);
        evaluate();
        return node;
    }
    public InputGraphNode addInput(NCPFElementDefinition resource, String displayName, String unit, double amount, RateUnit rateUnit){
        InputGraphNode node = new InputGraphNode(resource, displayName, unit, amount, rateUnit);
        node.refreshPorts();
        node.updateLayoutSize();
        float minX = GraphNode.GRID_SIZE*2;
        if(!nodes.isEmpty()){
            minX = Float.MAX_VALUE;
            for(GraphNode n : nodes){
                minX = Math.min(minX, n.x-node.width-GraphNode.GRID_SIZE*4);
            }
        }
        node.x = GraphNode.snapToGrid(minX);
        node.y = GraphNode.snapToGrid(GraphNode.GRID_SIZE*3);
        nodes.add(node);
        evaluate();
        return node;
    }
    public static class ResourceFlow{
        public final String displayName;
        public final String unit;
        public double ratePerTick;
        public ResourceFlow(String displayName, String unit, double ratePerTick){
            this.displayName = displayName;
            this.unit = unit;
            this.ratePerTick = ratePerTick;
        }
        public String format(){
            NodePort tmp = new NodePort("", NodePort.Direction.OUTPUT, null, displayName, unit, ratePerTick);
            return displayName+": "+tmp.formatRateWithUnit(ratePerTick);
        }
    }
    public static class GraphSummary{
        public int totalMachines = 0;
        public int totalSpeedUpgrades = 0;
        public int totalEnergyUpgrades = 0;
        public int targetsMet = 0;
        public int targetsTotal = 0;
        public double netPowerRF = 0;
        public final Map<String, ResourceFlow> rawInputs = new LinkedHashMap<>();
        public final Map<String, ResourceFlow> byproducts = new LinkedHashMap<>();
        public String toTooltipString(){
            StringBuilder sb = new StringBuilder();
            sb.append("Graph Summary\n");
            if(targetsTotal>0){
                sb.append("Targets: ").append(targetsMet).append(" / ").append(targetsTotal).append(" met\n");
            }
            sb.append("Machines: ").append(totalMachines);
            if(totalSpeedUpgrades>0||totalEnergyUpgrades>0){
                sb.append(" (").append(totalSpeedUpgrades).append(" Spd, ").append(totalEnergyUpgrades).append(" Eng)");
            }
            sb.append("\n");
            sb.append("Net Power: ").append(netPowerRF>=0?"+":"").append(RateUnit.formatNum(netPowerRF)).append(" RF/t");
            if(!rawInputs.isEmpty()){
                sb.append("\n\nRaw Inputs Needed:");
                for(ResourceFlow rf : rawInputs.values()){
                    sb.append("\n  ").append(rf.format());
                }
            }
            if(!byproducts.isEmpty()){
                sb.append("\n\nSurplus / Byproducts:");
                for(ResourceFlow rf : byproducts.values()){
                    sb.append("\n  ").append(rf.format());
                }
            }
            return sb.toString();
        }
    }
    public GraphSummary computeSummary(){
        GraphSummary summary = new GraphSummary();
        for(GraphNode node : nodes){
            summary.netPowerRF += node.powerOutputRF;
            if(node instanceof MachineGraphNode){
                MachineGraphNode m = (MachineGraphNode)node;
                if(MachineGraphNode.getRecipeTime(m.recipe)>0){
                    summary.totalMachines += Math.max(1, m.machineCount);
                    summary.totalSpeedUpgrades += m.speedUpgrades*Math.max(1, m.machineCount);
                    summary.totalEnergyUpgrades += m.energyUpgrades*Math.max(1, m.machineCount);
                }
                for(NodePort inPort : m.inputPorts){
                    if(!inPort.connectable||"RF/t".equals(inPort.unit))continue;
                    if(inPort.status==NodePort.Status.UNLINKED){
                        double r = inPort.demandedRate>1e-12?inPort.demandedRate:inPort.actualRate;
                        if(r>1e-12){
                            String key = inPort.displayName+"|"+inPort.unit;
                            summary.rawInputs.computeIfAbsent(key, k -> new ResourceFlow(inPort.displayName, inPort.unit, 0)).ratePerTick += r;
                        }
                    }
                }
            }else if(node instanceof InputGraphNode){
                InputGraphNode inNode = (InputGraphNode)node;
                if(!"RF/t".equals(inNode.unit)){
                    double r = inNode.getSupplyRatePerTick();
                    if(r>1e-12){
                        String key = inNode.displayName+"|"+inNode.unit;
                        summary.rawInputs.computeIfAbsent(key, k -> new ResourceFlow(inNode.displayName, inNode.unit, 0)).ratePerTick += r;
                    }
                }
            }else if(node instanceof TargetGraphNode){
                summary.targetsTotal++;
                if(node.overallStatus==NodePort.Status.OK)summary.targetsMet++;
            }
            if(!(node instanceof InputGraphNode)){
                for(NodePort outPort : node.outputPorts){
                    if(!outPort.connectable||"RF/t".equals(outPort.unit))continue;
                    double surplus = outPort.actualRate-outPort.usedRate;
                    if(surplus>1e-9){
                        String key = outPort.displayName+"|"+outPort.unit;
                        summary.byproducts.computeIfAbsent(key, k -> new ResourceFlow(outPort.displayName, outPort.unit, 0)).ratePerTick += surplus;
                    }
                }
            }
        }
        return summary;
    }
    public void removeNode(GraphNode node){
        if(node==null)return;
        links.removeIf(l -> l.sourceNode==node||l.targetNode==node);
        nodes.remove(node);
        if(node instanceof MultiblockGraphNode&&((MultiblockGraphNode)node).multiblock instanceof OverhaulTurbine){
            OverhaulTurbine t = (OverhaulTurbine)((MultiblockGraphNode)node).multiblock;
            t.linkedInputRate = -1;
            t.recalculate();
        }
        evaluate();
    }
    public void removeMultiblock(Multiblock multiblock){
        MultiblockGraphNode node = findNode(multiblock);
        if(node!=null)removeNode(node);
    }
    public GraphLink addLink(GraphNode sourceNode, String sourcePortId, GraphNode targetNode, String targetPortId){
        if(sourceNode==null||targetNode==null||sourceNode==targetNode)return null;
        NodePort src = sourceNode.getOutputPort(sourcePortId);
        NodePort dst = targetNode.getInputPort(targetPortId);
        if(src==null||dst==null||!src.canConnectTo(dst))return null;
        for(GraphLink existing : links){
            if(existing.sourceNode==sourceNode&&existing.sourcePortId.equals(sourcePortId)
                    &&existing.targetNode==targetNode&&existing.targetPortId.equals(targetPortId)){
                return existing;
            }
        }
        GraphLink link = new GraphLink(sourceNode, sourcePortId, targetNode, targetPortId);
        links.add(link);
        evaluate();
        return link;
    }
    public void removeLink(GraphLink link){
        if(link==null)return;
        if(links.remove(link)){
            evaluate();
        }
    }
    public void evaluate(){
        evaluator.evaluate(this);
    }
    /**
     * Prunes nodes referencing multiblocks that are no longer in {@code activeMultiblocks}.
     */
    public void syncWithMultiblocks(List<Multiblock> activeMultiblocks){
        List<GraphNode> toRemove = new ArrayList<>();
        for(GraphNode node : nodes){
            if(node instanceof MultiblockGraphNode){
                if(!activeMultiblocks.contains(((MultiblockGraphNode)node).multiblock)){
                    toRemove.add(node);
                }
            }
        }
        for(GraphNode node : toRemove){
            links.removeIf(l -> l.sourceNode==node||l.targetNode==node);
            nodes.remove(node);
        }
        if(!nodes.isEmpty())evaluate();
    }
    /**
     * Arranges nodes cleanly left-to-right by topological depth.
     */
    public void autoLayout(){
        if(nodes.isEmpty())return;
        Map<GraphNode, Integer> depth = new HashMap<>();
        Map<GraphNode, Integer> inDeg = new HashMap<>();
        for(GraphNode n : nodes){
            depth.put(n, 0);
            inDeg.put(n, 0);
        }
        for(GraphLink l : links){
            if(inDeg.containsKey(l.targetNode)){
                inDeg.put(l.targetNode, inDeg.get(l.targetNode)+1);
            }
        }
        ArrayDeque<GraphNode> q = new ArrayDeque<>();
        for(GraphNode n : nodes){
            if(inDeg.get(n)==0)q.add(n);
        }
        while(!q.isEmpty()){
            GraphNode curr = q.poll();
            int d = depth.get(curr);
            for(GraphLink l : links){
                if(l.sourceNode==curr&&inDeg.containsKey(l.targetNode)){
                    depth.put(l.targetNode, Math.max(depth.get(l.targetNode), d+1));
                    int nd = inDeg.get(l.targetNode)-1;
                    inDeg.put(l.targetNode, nd);
                    if(nd==0)q.add(l.targetNode);
                }
            }
        }
        Map<Integer, List<GraphNode>> columns = new HashMap<>();
        int maxCol = 0;
        for(GraphNode n : nodes){
            int col = depth.getOrDefault(n, 0);
            maxCol = Math.max(maxCol, col);
            columns.computeIfAbsent(col, k -> new ArrayList<>()).add(n);
        }
        float colSpacing = GraphNode.GRID_SIZE*21;
        float rowSpacing = GraphNode.GRID_SIZE*2;
        for(int col = 0; col<=maxCol; col++){
            List<GraphNode> colNodes = columns.get(col);
            if(colNodes==null)continue;
            float yCursor = GraphNode.GRID_SIZE*3;
            for(GraphNode n : colNodes){
                n.x = GraphNode.snapToGrid(GraphNode.GRID_SIZE*2+col*colSpacing);
                n.y = GraphNode.snapToGrid(yCursor);
                yCursor = GraphNode.snapToGrid(yCursor+n.height+rowSpacing);
            }
        }
    }
}
