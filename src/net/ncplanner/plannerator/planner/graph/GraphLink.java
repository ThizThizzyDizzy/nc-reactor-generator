package net.ncplanner.plannerator.planner.graph;
import java.util.UUID;
public class GraphLink{
    public enum Status{
        OK,
        UNDERFED,
        OVERLOADED,
        BOTTLENECKED,
        INCOMPATIBLE
    }
    public final String id;
    public final GraphNode sourceNode;
    public final String sourcePortId;
    public final GraphNode targetNode;
    public final String targetPortId;
    public double flowRate;
    public double excessRate;
    public Status status = Status.OK;
    public GraphLink(GraphNode sourceNode, String sourcePortId, GraphNode targetNode, String targetPortId){
        this(UUID.randomUUID().toString(), sourceNode, sourcePortId, targetNode, targetPortId);
    }
    public GraphLink(String id, GraphNode sourceNode, String sourcePortId, GraphNode targetNode, String targetPortId){
        this.id = id;
        this.sourceNode = sourceNode;
        this.sourcePortId = sourcePortId;
        this.targetNode = targetNode;
        this.targetPortId = targetPortId;
    }
    public NodePort getSourcePort(){
        return sourceNode==null?null:sourceNode.getOutputPort(sourcePortId);
    }
    public NodePort getTargetPort(){
        return targetNode==null?null:targetNode.getInputPort(targetPortId);
    }
    public boolean isValid(){
        NodePort src = getSourcePort();
        NodePort dst = getTargetPort();
        return src!=null&&dst!=null&&src.canConnectTo(dst);
    }
}
