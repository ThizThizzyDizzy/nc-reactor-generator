package net.ncplanner.plannerator.planner.graph;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
/**
 * Deterministic fixed-point evaluator for a {@link ProcessingGraph}.
 * Supports both DAGs and cyclic/looping chains (e.g. fuel reprocessing or coolant loops):
 * assumes chains start fully saturated and relaxes monotonically to the steady-state
 * throughput limited only by the weakest link (which runs at full speed).
 */
public class GraphEvaluator{
    private static final int MAX_ITERATIONS = 64;
    private static final double CONVERGENCE_EPS = 1e-9;
    public void evaluate(ProcessingGraph graph){
        // 1. Refresh all node ports so structural/recipe/upgrade changes are reflected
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
        // 2. Validate links & build adjacency
        Map<GraphNode, Integer> inDegree = new HashMap<>();
        Map<GraphNode, List<GraphLink>> outgoingByNode = new HashMap<>();
        Map<GraphNode, List<GraphLink>> incomingByNode = new HashMap<>();
        List<GraphLink> validLinks = new ArrayList<>();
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
            validLinks.add(link);
            outgoingByNode.get(link.sourceNode).add(link);
            incomingByNode.get(link.targetNode).add(link);
            inDegree.put(link.targetNode, inDegree.get(link.targetNode)+1);
        }
        // Deterministic evaluation order: topological order first, then any cyclic nodes in graph order
        ArrayDeque<GraphNode> queue = new ArrayDeque<>();
        for(GraphNode node : graph.nodes){
            if(inDegree.get(node)==0)queue.add(node);
        }
        List<GraphNode> evalOrder = new ArrayList<>();
        while(!queue.isEmpty()){
            GraphNode current = queue.poll();
            evalOrder.add(current);
            for(GraphLink link : outgoingByNode.get(current)){
                GraphNode next = link.targetNode;
                int deg = inDegree.get(next)-1;
                inDegree.put(next, deg);
                if(deg==0)queue.add(next);
            }
        }
        Set<GraphNode> visited = new HashSet<>(evalOrder);
        for(GraphNode node : graph.nodes){
            if(!visited.contains(node))evalOrder.add(node);
        }
        // 3. Initialize links as saturated so loops start at full nominal speed and relax to the weakest link
        Map<GraphLink, Double> linkSupplied = new HashMap<>();
        for(GraphLink link : validLinks){
            NodePort src = link.getSourcePort();
            NodePort dst = link.getTargetPort();
            double initFlow = 0;
            if(src!=null&&src.rate>0)initFlow = src.rate;
            if(link.sourceNode instanceof MachineGraphNode&&MachineGraphNode.getRecipeTime(((MachineGraphNode)link.sourceNode).recipe)<=0){
                // Instant crafting node: start saturated at downstream demand so loops don't starve at iter 0
                if(dst!=null&&dst.rate>0)initFlow = Math.max(initFlow, dst.rate);
            }
            linkSupplied.put(link, initFlow);
            link.flowRate = initFlow;
        }
        // 4. Iterative fixed-point propagation
        for(int iter = 0; iter<MAX_ITERATIONS; iter++){
            double maxDelta = 0;
            for(GraphNode node : evalOrder){
                node.diagnostics.clear();
                node.summaryLines.clear();
                Map<String, Double> suppliedInputs = new HashMap<>();
                for(GraphLink inLink : incomingByNode.get(node)){
                    double supplied = linkSupplied.getOrDefault(inLink, 0.0);
                    suppliedInputs.merge(inLink.targetPortId, supplied, Double::sum);
                }
                node.evaluate(suppliedInputs);
                // Propagate this node's output rates along its outgoing links
                Map<String, List<GraphLink>> outByPort = new HashMap<>();
                for(GraphLink outLink : outgoingByNode.get(node)){
                    outByPort.computeIfAbsent(outLink.sourcePortId, k -> new ArrayList<>()).add(outLink);
                }
                for(NodePort outPort : node.outputPorts){
                    List<GraphLink> links = outByPort.get(outPort.id);
                    if(links==null||links.isEmpty())continue;
                    double produced = Math.max(0, outPort.actualRate);
                    if(links.size()==1){
                        GraphLink link = links.get(0);
                        double prev = linkSupplied.getOrDefault(link, 0.0);
                        maxDelta = Math.max(maxDelta, Math.abs(produced-prev));
                        link.flowRate = produced;
                        linkSupplied.put(link, produced);
                    }else{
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
                            double prev = linkSupplied.getOrDefault(link, 0.0);
                            maxDelta = Math.max(maxDelta, Math.abs(share-prev));
                            link.flowRate = share;
                            linkSupplied.put(link, share);
                        }
                    }
                }
            }
            if(maxDelta<=CONVERGENCE_EPS)break;
        }
        // 5. Final status, usedRate, excessRate, and layout pass
        for(GraphNode node : graph.nodes){
            for(NodePort outPort : node.outputPorts){
                outPort.usedRate = 0;
                outPort.status = NodePort.Status.UNLINKED;
            }
        }
        for(GraphNode node : evalOrder){
            Map<String, Double> suppliedInputs = new HashMap<>();
            for(GraphLink inLink : incomingByNode.get(node)){
                double supplied = linkSupplied.getOrDefault(inLink, 0.0);
                suppliedInputs.merge(inLink.targetPortId, supplied, Double::sum);
            }
            for(GraphLink inLink : incomingByNode.get(node)){
                NodePort targetPort = inLink.getTargetPort();
                if(targetPort==null)continue;
                inLink.excessRate = 0;
                if(targetPort.status==NodePort.Status.BOTTLENECKED){
                    inLink.status = GraphLink.Status.BOTTLENECKED;
                    double totalIn = suppliedInputs.getOrDefault(inLink.targetPortId, 0.0);
                    double excessTotal = Math.max(0, totalIn-targetPort.maxRate);
                    if(totalIn>0)inLink.excessRate = excessTotal*(inLink.flowRate/totalIn);
                }else if(targetPort.status==NodePort.Status.OVERLOADED){
                    inLink.status = GraphLink.Status.OVERLOADED;
                    double totalIn = suppliedInputs.getOrDefault(inLink.targetPortId, 0.0);
                    double excessTotal = Math.max(0, totalIn-targetPort.rate);
                    if(totalIn>0)inLink.excessRate = excessTotal*(inLink.flowRate/totalIn);
                }else if(targetPort.status==NodePort.Status.UNDERFED){
                    inLink.status = GraphLink.Status.UNDERFED;
                }else{
                    inLink.status = GraphLink.Status.OK;
                }
                NodePort srcPort = inLink.getSourcePort();
                if(srcPort!=null){
                    if("RF/t".equals(targetPort.unit)){
                        double totalIn = suppliedInputs.getOrDefault(inLink.targetPortId, 0.0);
                        double consumed = totalIn>0?targetPort.actualRate*(inLink.flowRate/totalIn):0;
                        srcPort.usedRate += Math.min(inLink.flowRate, Math.max(0, consumed));
                    }else{
                        srcPort.usedRate += Math.max(0, inLink.flowRate-inLink.excessRate);
                    }
                }
            }
            for(NodePort outPort : node.outputPorts){
                boolean hasOut = false;
                for(GraphLink outLink : outgoingByNode.get(node)){
                    if(outLink.sourcePortId.equals(outPort.id)){ hasOut = true; break; }
                }
                if(hasOut){
                    outPort.status = outPort.actualRate>1e-12?NodePort.Status.OK:NodePort.Status.BOTTLENECKED;
                }
            }
            node.updateLayoutSize();
        }
    }
}
