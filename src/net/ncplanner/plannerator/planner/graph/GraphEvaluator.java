package net.ncplanner.plannerator.planner.graph;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
/**
 * One-time topological evaluator for a {@link ProcessingGraph}.
 * Designed so cyclic/loop solving (e.g. iterative fixed-point for MSR->HX->Turbine->Condenser loops)
 * can be plugged in later without changing the graph data model or node contracts.
 */
public class GraphEvaluator{
    public void evaluate(ProcessingGraph graph){
        // 1. Refresh all node ports so structural/recipe changes are reflected
        for(GraphNode node : graph.nodes){
            node.refreshPorts();
            node.diagnostics.clear();
            node.summaryLines.clear();
            node.powerOutputRF = 0;
            node.throughputScale = 1;
            node.overallStatus = NodePort.Status.UNLINKED;
            for(NodePort p : node.inputPorts){
                p.actualRate = 0;
                p.status = NodePort.Status.UNLINKED;
            }
            for(NodePort p : node.outputPorts){
                p.actualRate = p.rate;
                p.usedRate = 0;
                p.status = NodePort.Status.UNLINKED;
            }
        }
        // 2. Filter valid links & build adjacency for topological sort (Kahn's algorithm)
        Map<GraphNode, Integer> inDegree = new HashMap<>();
        Map<GraphNode, List<GraphLink>> outgoingByNode = new HashMap<>();
        Map<GraphNode, List<GraphLink>> incomingByNode = new HashMap<>();
        for(GraphNode node : graph.nodes){
            inDegree.put(node, 0);
            outgoingByNode.put(node, new ArrayList<>());
            incomingByNode.put(node, new ArrayList<>());
        }
        for(GraphLink link : graph.links){
            link.flowRate = 0;
            link.excessRate = 0;
            if(!link.isValid()){
                link.status = GraphLink.Status.INCOMPATIBLE;
                if(link.targetNode!=null){
                    link.targetNode.diagnostics.add(new NodeDiagnostic(NodeDiagnostic.Severity.ERROR,
                            "Incompatible link from "+(link.sourceNode!=null?link.sourceNode.getTitle():"?"), link.targetPortId));
                }
                continue;
            }
            link.status = GraphLink.Status.OK;
            outgoingByNode.get(link.sourceNode).add(link);
            incomingByNode.get(link.targetNode).add(link);
            inDegree.put(link.targetNode, inDegree.get(link.targetNode)+1);
        }
        ArrayDeque<GraphNode> queue = new ArrayDeque<>();
        for(GraphNode node : graph.nodes){
            if(inDegree.get(node)==0)queue.add(node);
        }
        List<GraphNode> topoOrder = new ArrayList<>();
        while(!queue.isEmpty()){
            GraphNode current = queue.poll();
            topoOrder.add(current);
            for(GraphLink link : outgoingByNode.get(current)){
                GraphNode next = link.targetNode;
                int deg = inDegree.get(next)-1;
                inDegree.put(next, deg);
                if(deg==0)queue.add(next);
            }
        }
        // Detect cycles (nodes not reached by Kahn's algorithm)
        Set<GraphNode> visited = new HashSet<>(topoOrder);
        if(visited.size()<graph.nodes.size()){
            for(GraphNode node : graph.nodes){
                if(!visited.contains(node)){
                    node.diagnostics.add(new NodeDiagnostic(NodeDiagnostic.Severity.WARNING,
                            "Loop detected (cycle evaluation not yet implemented)"));
                    topoOrder.add(node);
                }
            }
        }
        // 3. Evaluate nodes in topological order and propagate output flows along outgoing links
        Map<GraphLink, Double> linkSupplied = new HashMap<>();
        for(GraphNode node : topoOrder){
            Map<String, Double> suppliedInputs = new HashMap<>();
            for(GraphLink inLink : incomingByNode.get(node)){
                double supplied = linkSupplied.getOrDefault(inLink, 0.0);
                suppliedInputs.merge(inLink.targetPortId, supplied, Double::sum);
            }
            node.evaluate(suppliedInputs);
            // Update incoming link statuses based on evaluated target port
            for(GraphLink inLink : incomingByNode.get(node)){
                NodePort targetPort = inLink.getTargetPort();
                if(targetPort==null)continue;
                if(targetPort.status==NodePort.Status.BOTTLENECKED){
                    inLink.status = GraphLink.Status.BOTTLENECKED;
                    double totalIn = suppliedInputs.getOrDefault(inLink.targetPortId, 0.0);
                    double excessTotal = Math.max(0, totalIn-targetPort.maxRate);
                    if(totalIn>0)inLink.excessRate = excessTotal*(inLink.flowRate/totalIn);
                }else if(targetPort.status==NodePort.Status.OVERLOADED){
                    inLink.status = GraphLink.Status.OVERLOADED;
                }else if(targetPort.status==NodePort.Status.UNDERFED){
                    inLink.status = GraphLink.Status.UNDERFED;
                }else{
                    inLink.status = GraphLink.Status.OK;
                }
                NodePort srcPort = inLink.getSourcePort();
                if(srcPort!=null){
                    srcPort.usedRate += Math.max(0, inLink.flowRate-inLink.excessRate);
                }
            }
            // Distribute each output port's actualRate across its outgoing links
            Map<String, List<GraphLink>> outByPort = new HashMap<>();
            for(GraphLink outLink : outgoingByNode.get(node)){
                outByPort.computeIfAbsent(outLink.sourcePortId, k -> new ArrayList<>()).add(outLink);
            }
            for(NodePort outPort : node.outputPorts){
                List<GraphLink> links = outByPort.get(outPort.id);
                if(links==null||links.isEmpty()){
                    outPort.status = NodePort.Status.UNLINKED;
                    continue;
                }
                double produced = Math.max(0, outPort.actualRate);
                if(links.size()==1){
                    GraphLink link = links.get(0);
                    link.flowRate = produced;
                    linkSupplied.put(link, produced);
                }else{
                    // Fan-out: split proportionally to downstream nominal demand (fallback to equal split)
                    double totalDemand = 0;
                    for(GraphLink link : links){
                        NodePort dst = link.getTargetPort();
                        if(dst!=null&&dst.rate>0)totalDemand += dst.rate;
                    }
                    for(GraphLink link : links){
                        NodePort dst = link.getTargetPort();
                        double share = (totalDemand>0&&dst!=null&&dst.rate>0)
                                ?(produced*(dst.rate/totalDemand))
                                :(produced/links.size());
                        link.flowRate = share;
                        linkSupplied.put(link, share);
                    }
                }
                outPort.status = produced>0?NodePort.Status.OK:NodePort.Status.BOTTLENECKED;
            }
            node.updateLayoutSize();
        }
    }
}
