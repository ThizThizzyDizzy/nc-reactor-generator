package net.ncplanner.plannerator.planner.ncpf.module;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.ncplanner.plannerator.multiblock.Multiblock;
import net.ncplanner.plannerator.ncpf.NCPFElement;
import net.ncplanner.plannerator.ncpf.io.NCPFList;
import net.ncplanner.plannerator.ncpf.io.NCPFObject;
import net.ncplanner.plannerator.ncpf.module.NCPFMachineRecipesModule;
import net.ncplanner.plannerator.ncpf.module.NCPFModule;
import net.ncplanner.plannerator.planner.Core;
import net.ncplanner.plannerator.planner.graph.GraphLink;
import net.ncplanner.plannerator.planner.graph.GraphNode;
import net.ncplanner.plannerator.planner.graph.InputGraphNode;
import net.ncplanner.plannerator.planner.graph.MachineGraphNode;
import net.ncplanner.plannerator.planner.graph.MultiblockGraphNode;
import net.ncplanner.plannerator.planner.graph.NodePort;
import net.ncplanner.plannerator.planner.graph.ProcessingGraph;
import net.ncplanner.plannerator.planner.graph.RateUnit;
import net.ncplanner.plannerator.planner.graph.TargetGraphNode;
import net.ncplanner.plannerator.planner.module.CoreModule;
import net.ncplanner.plannerator.planner.ncpf.annotation.RegisterWith;
@RegisterWith(module = CoreModule.class)
public class ProcessingGraphModule extends NCPFModule{
    public NCPFList nodesData = new NCPFList();
    public NCPFList linksData = new NCPFList();
    public ProcessingGraphModule(){
        super("plannerator:processing_graph");
    }
    @Override
    public void conglomerate(NCPFModule addon){
    }
    @Override
    public void convertFromObject(NCPFObject ncpf){
        nodesData = ncpf.getNCPFList("nodes");
        if(nodesData==null)nodesData = new NCPFList();
        linksData = ncpf.getNCPFList("links");
        if(linksData==null)linksData = new NCPFList();
    }
    @Override
    public void convertToObject(NCPFObject ncpf){
        if(!nodesData.isEmpty())ncpf.setNCPFList("nodes", nodesData);
        if(!linksData.isEmpty())ncpf.setNCPFList("links", linksData);
    }
    private static int getConnectablePortIndex(List<NodePort> ports, String portId){
        int idx = 0;
        for(NodePort port : ports){
            if(!port.connectable)continue;
            if(port.id.equals(portId))return idx;
            idx++;
        }
        return -1;
    }
    private static NodePort getConnectablePortByIndex(List<NodePort> ports, int targetIndex){
        if(targetIndex<0)return null;
        int idx = 0;
        for(NodePort port : ports){
            if(!port.connectable)continue;
            if(idx==targetIndex)return port;
            idx++;
        }
        return null;
    }
    public void writeFromGraph(ProcessingGraph graph, List<Multiblock> multiblocks){
        nodesData = new NCPFList();
        linksData = new NCPFList();
        Map<GraphNode, Integer> nodeIndices = new IdentityHashMap<>();
        for(GraphNode node : graph.nodes){
            if(node instanceof MultiblockGraphNode){
                int designIdx = multiblocks.indexOf(((MultiblockGraphNode)node).multiblock);
                if(designIdx<0)continue;
                int nodeIdx = nodesData.size();
                nodeIndices.put(node, nodeIdx);
                NCPFObject obj = new NCPFObject();
                obj.setString("type", "multiblock");
                obj.setInteger("design_index", designIdx);
                obj.setFloat("x", node.x);
                obj.setFloat("y", node.y);
                nodesData.add(obj);
            }else if(node instanceof MachineGraphNode){
                MachineGraphNode mNode = (MachineGraphNode)node;
                int nodeIdx = nodesData.size();
                nodeIndices.put(node, nodeIdx);
                NCPFObject obj = new NCPFObject();
                obj.setString("type", "machine");
                obj.setString("machine_id", mNode.machineId);
                obj.setInteger("recipe_index", mNode.recipeIndex);
                obj.setInteger("count", mNode.machineCount);
                if(mNode.speedUpgrades>0)obj.setInteger("speed_upgrades", mNode.speedUpgrades);
                if(mNode.energyUpgrades>0)obj.setInteger("energy_upgrades", mNode.energyUpgrades);
                obj.setFloat("x", node.x);
                obj.setFloat("y", node.y);
                nodesData.add(obj);
            }else if(node instanceof TargetGraphNode){
                TargetGraphNode tNode = (TargetGraphNode)node;
                int nodeIdx = nodesData.size();
                nodeIndices.put(node, nodeIdx);
                NCPFObject obj = new NCPFObject();
                obj.setString("type", "target");
                obj.setString("display_name", tNode.displayName);
                obj.setString("unit", tNode.unit);
                obj.setDouble("amount", tNode.targetAmount);
                obj.setString("rate_unit", tNode.rateUnit.name());
                if(tNode.resource!=null&&!"RF/t".equals(tNode.unit)){
                    NCPFElement elem = new NCPFElement();
                    elem.definition = tNode.resource;
                    obj.setDefinedNCPFObject("resource", elem);
                }
                obj.setFloat("x", node.x);
                obj.setFloat("y", node.y);
                nodesData.add(obj);
            }else if(node instanceof InputGraphNode){
                InputGraphNode iNode = (InputGraphNode)node;
                int nodeIdx = nodesData.size();
                nodeIndices.put(node, nodeIdx);
                NCPFObject obj = new NCPFObject();
                obj.setString("type", "input");
                obj.setString("display_name", iNode.displayName);
                obj.setString("unit", iNode.unit);
                obj.setDouble("amount", iNode.supplyAmount);
                obj.setString("rate_unit", iNode.rateUnit.name());
                if(iNode.resource!=null&&!"RF/t".equals(iNode.unit)){
                    NCPFElement elem = new NCPFElement();
                    elem.definition = iNode.resource;
                    obj.setDefinedNCPFObject("resource", elem);
                }
                obj.setFloat("x", node.x);
                obj.setFloat("y", node.y);
                nodesData.add(obj);
            }
        }
        for(GraphLink link : graph.links){
            Integer srcNodeIdx = nodeIndices.get(link.sourceNode);
            Integer dstNodeIdx = nodeIndices.get(link.targetNode);
            if(srcNodeIdx==null||dstNodeIdx==null)continue;
            int srcPortIdx = getConnectablePortIndex(link.sourceNode.outputPorts, link.sourcePortId);
            int dstPortIdx = getConnectablePortIndex(link.targetNode.inputPorts, link.targetPortId);
            if(srcPortIdx<0||dstPortIdx<0)continue;
            NCPFObject obj = new NCPFObject();
            obj.setInteger("source_node", srcNodeIdx);
            obj.setInteger("source_port", srcPortIdx);
            obj.setInteger("target_node", dstNodeIdx);
            obj.setInteger("target_port", dstPortIdx);
            linksData.add(obj);
        }
    }
    public void readIntoGraph(ProcessingGraph graph, List<Multiblock> multiblocks){
        graph.clear();
        List<GraphNode> loadedNodes = new ArrayList<>();
        for(int i = 0; i<nodesData.size(); i++){
            NCPFObject obj = nodesData.getNCPFObject(i);
            GraphNode node = null;
            if(obj!=null&&"multiblock".equals(obj.getString("type"))){
                Integer designIdx = obj.getInteger("design_index");
                if(designIdx!=null&&designIdx>=0&&designIdx<multiblocks.size()){
                    MultiblockGraphNode mbNode = new MultiblockGraphNode(multiblocks.get(designIdx));
                    Float x = obj.getFloat("x");
                    Float y = obj.getFloat("y");
                    if(x!=null)mbNode.x = x;
                    if(y!=null)mbNode.y = y;
                    mbNode.refreshPorts();
                    mbNode.updateLayoutSize();
                    graph.nodes.add(mbNode);
                    node = mbNode;
                }
            }else if(obj!=null&&"machine".equals(obj.getString("type"))){
                String machineId = obj.getString("machine_id");
                Integer recipeIdx = obj.getInteger("recipe_index");
                Integer count = obj.getInteger("count");
                if(machineId!=null){
                    NCPFElement recipe = null;
                    int resolvedIdx = recipeIdx!=null?recipeIdx:0;
                    NCPFMachineRecipesModule mr = Core.project!=null?Core.project.getMachineRecipes():null;
                    if(mr!=null&&mr.machines.containsKey(machineId)){
                        List<NCPFElement> effRecipes = mr.getEffectiveRecipes(machineId);
                        if(resolvedIdx>=0&&resolvedIdx<effRecipes.size()){
                            recipe = effRecipes.get(resolvedIdx);
                        }else if(!effRecipes.isEmpty()){
                            resolvedIdx = 0;
                            recipe = effRecipes.get(0);
                        }
                    }
                    MachineGraphNode mNode = new MachineGraphNode(machineId, resolvedIdx, recipe);
                    if(count!=null&&count>0)mNode.machineCount = count;
                    Integer spd = obj.getInteger("speed_upgrades");
                    Integer eng = obj.getInteger("energy_upgrades");
                    if(spd!=null&&spd>0)mNode.speedUpgrades = Math.min(64, spd);
                    if(eng!=null&&eng>0)mNode.energyUpgrades = Math.min(64, eng);
                    Float x = obj.getFloat("x");
                    Float y = obj.getFloat("y");
                    if(x!=null)mNode.x = x;
                    if(y!=null)mNode.y = y;
                    mNode.refreshPorts();
                    mNode.updateLayoutSize();
                    graph.nodes.add(mNode);
                    node = mNode;
                }
            }else if(obj!=null&&"target".equals(obj.getString("type"))){
                String dn = obj.getString("display_name");
                String unit = obj.getString("unit");
                Double amount = obj.getDouble("amount");
                RateUnit ru = RateUnit.fromName(obj.getString("rate_unit"));
                net.ncplanner.plannerator.ncpf.element.NCPFElementDefinition res = "RF/t".equals(unit)?NodePort.RF_RESOURCE:null;
                if(res==null&&obj.containsKey("resource")){
                    NCPFElement elem = obj.getDefinedNCPFObject("resource", NCPFElement::new);
                    if(elem!=null)res = elem.definition;
                }
                TargetGraphNode tNode = new TargetGraphNode(res, dn, unit, amount!=null?amount:64, ru);
                Float x = obj.getFloat("x");
                Float y = obj.getFloat("y");
                if(x!=null)tNode.x = x;
                if(y!=null)tNode.y = y;
                tNode.refreshPorts();
                tNode.updateLayoutSize();
                graph.nodes.add(tNode);
                node = tNode;
            }else if(obj!=null&&"input".equals(obj.getString("type"))){
                String dn = obj.getString("display_name");
                String unit = obj.getString("unit");
                Double amount = obj.getDouble("amount");
                RateUnit ru = RateUnit.fromName(obj.getString("rate_unit"));
                net.ncplanner.plannerator.ncpf.element.NCPFElementDefinition res = "RF/t".equals(unit)?NodePort.RF_RESOURCE:null;
                if(res==null&&obj.containsKey("resource")){
                    NCPFElement elem = obj.getDefinedNCPFObject("resource", NCPFElement::new);
                    if(elem!=null)res = elem.definition;
                }
                InputGraphNode iNode = new InputGraphNode(res, dn, unit, amount!=null?amount:64, ru);
                Float x = obj.getFloat("x");
                Float y = obj.getFloat("y");
                if(x!=null)iNode.x = x;
                if(y!=null)iNode.y = y;
                iNode.refreshPorts();
                iNode.updateLayoutSize();
                graph.nodes.add(iNode);
                node = iNode;
            }
            loadedNodes.add(node);
        }
        for(int i = 0; i<linksData.size(); i++){
            NCPFObject obj = linksData.getNCPFObject(i);
            if(obj==null)continue;
            Integer srcNodeIdx = obj.getInteger("source_node");
            Integer srcPortIdx = obj.getInteger("source_port");
            Integer dstNodeIdx = obj.getInteger("target_node");
            Integer dstPortIdx = obj.getInteger("target_port");
            if(srcNodeIdx==null||srcPortIdx==null||dstNodeIdx==null||dstPortIdx==null)continue;
            if(srcNodeIdx<0||srcNodeIdx>=loadedNodes.size()||dstNodeIdx<0||dstNodeIdx>=loadedNodes.size())continue;
            GraphNode src = loadedNodes.get(srcNodeIdx);
            GraphNode dst = loadedNodes.get(dstNodeIdx);
            if(src==null||dst==null)continue;
            NodePort srcPort = getConnectablePortByIndex(src.outputPorts, srcPortIdx);
            NodePort dstPort = getConnectablePortByIndex(dst.inputPorts, dstPortIdx);
            if(srcPort!=null&&dstPort!=null){
                graph.links.add(new GraphLink(src, srcPort.id, dst, dstPort.id));
            }
        }
        if(!graph.nodes.isEmpty())graph.evaluate();
    }
    public boolean isEmpty(){
        return nodesData.isEmpty()&&linksData.isEmpty();
    }
}
