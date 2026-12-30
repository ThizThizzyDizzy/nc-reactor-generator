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
                p.demandedRate = 0;
                p.status = NodePort.Status.UNLINKED;
            }
            for(NodePort p : node.outputPorts){
                p.actualRate = p.rate;
                p.usedRate = 0;
                p.demandedRate = 0;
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
        // 2b. Backward demand propagation (with Tarjan SCC linear solver for cyclic/recycling loops)
        Set<GraphNode> unsustainableLoopNodes = propagateBackwardDemand(graph, outgoingByNode, incomingByNode);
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
            if(unsustainableLoopNodes.contains(node)){
                node.diagnostics.add(new NodeDiagnostic(NodeDiagnostic.Severity.WARNING, "Unsustainable recycling loop (net-loss cycle)"));
            }
            node.updateLayoutSize();
        }
    }
    /**
     * Propagates downstream demand backward from Target/Multiblock nodes through machines,
     * using Tarjan's SCC decomposition and a small linear system solve for cyclic/recycling loops.
     */
    private Set<GraphNode> propagateBackwardDemand(
            ProcessingGraph graph,
            Map<GraphNode, List<GraphLink>> outgoingByNode,
            Map<GraphNode, List<GraphLink>> incomingByNode){
        Set<GraphNode> unsustainableNodes = new HashSet<>();
        List<List<GraphNode>> sccs = computeTarjanSCCs(graph.nodes, outgoingByNode);
        // Tarjan emits SCCs in reverse topological order (sinks/targets first, upstream producers last)
        for(List<GraphNode> scc : sccs){
            if(scc.size()==1){
                GraphNode node = scc.get(0);
                boolean hasSelfLoop = false;
                for(GraphLink l : outgoingByNode.get(node)){
                    if(l.targetNode==node){ hasSelfLoop = true; break; }
                }
                if(!hasSelfLoop){
                    propagateSingleNodeDemand(node, incomingByNode);
                    continue;
                }
            }
            solveCyclicSCCDemand(scc, outgoingByNode, incomingByNode, unsustainableNodes);
        }
        return unsustainableNodes;
    }
    private void propagateSingleNodeDemand(GraphNode node, Map<GraphNode, List<GraphLink>> incomingByNode){
        if(node instanceof TargetGraphNode){
            TargetGraphNode tNode = (TargetGraphNode)node;
            NodePort inPort = tNode.getInputPort(TargetGraphNode.PORT_ID);
            if(inPort!=null){
                inPort.demandedRate = tNode.getTargetRatePerTick();
                distributePortDemandBackward(node, inPort, inPort.demandedRate, incomingByNode, null);
            }
        }else if(node instanceof MultiblockGraphNode){
            for(NodePort inPort : node.inputPorts){
                if(!inPort.connectable)continue;
                List<GraphLink> portLinks = getIncomingLinksForPort(incomingByNode.get(node), inPort.id);
                if(!portLinks.isEmpty()&&inPort.rate>0){
                    inPort.demandedRate = Math.max(inPort.demandedRate, inPort.rate);
                    distributePortDemandBackward(node, inPort, inPort.demandedRate, incomingByNode, null);
                }
            }
        }else if(node instanceof MachineGraphNode){
            MachineGraphNode mNode = (MachineGraphNode)node;
            double reqCrafts = mNode.getDemandedCraftsPerTick();
            if(reqCrafts<=1e-12)return;
            List<net.ncplanner.plannerator.ncpf.NCPFElementStack> ins = mNode.getCachedInputs();
            for(int i = 0; i<mNode.inputPorts.size()&&i<ins.size(); i++){
                NodePort inPort = mNode.inputPorts.get(i);
                int amt = ins.get(i).amount;
                if(amt>0){
                    inPort.demandedRate = amt*reqCrafts;
                    distributePortDemandBackward(node, inPort, inPort.demandedRate, incomingByNode, null);
                }
            }
            NodePort rfPort = mNode.getInputPort("in:rf_draw");
            if(rfPort!=null&&MachineGraphNode.getRecipeTime(mNode.recipe)>0){
                double basePower = MachineGraphNode.getRecipePower(mNode.recipe);
                MachineGraphNode.MachineSizing opt = mNode.computeOptimalSizing(reqCrafts);
                double sMult = mNode.supportsUpgrades()?(1.0+opt.speedUpgrades):1.0;
                double eMult = mNode.supportsUpgrades()?(1.0+opt.energyUpgrades):1.0;
                double pMult = (sMult*sMult)/eMult;
                double effTime = MachineGraphNode.getRecipeTime(mNode.recipe)/sMult;
                double duty = Math.min(1.0, (reqCrafts*effTime)/Math.max(1, opt.machineCount));
                rfPort.demandedRate = Math.ceil(basePower*pMult)*opt.machineCount*duty;
                distributePortDemandBackward(node, rfPort, rfPort.demandedRate, incomingByNode, null);
            }
        }
    }
    private void solveCyclicSCCDemand(
            List<GraphNode> scc,
            Map<GraphNode, List<GraphLink>> outgoingByNode,
            Map<GraphNode, List<GraphLink>> incomingByNode,
            Set<GraphNode> unsustainableNodes){
        Set<GraphNode> sccSet = new HashSet<>(scc);
        int k = scc.size();
        Map<GraphNode, Integer> idxMap = new HashMap<>();
        for(int i = 0; i<k; i++)idxMap.put(scc.get(i), i);
        // External demand on each node's output ports was already accumulated by downstream SCCs
        double[] extCrafts = new double[k];
        int[] bindingOutIdx = new int[k];
        for(int i = 0; i<k; i++){
            GraphNode n = scc.get(i);
            bindingOutIdx[i] = 0;
            if(n instanceof MachineGraphNode){
                MachineGraphNode m = (MachineGraphNode)n;
                List<net.ncplanner.plannerator.ncpf.NCPFElementStack> outs = m.getCachedOutputs();
                double best = 0;
                for(int p = 0; p<m.outputPorts.size()&&p<outs.size(); p++){
                    int amt = outs.get(p).amount;
                    if(amt>0){
                        double c = m.outputPorts.get(p).demandedRate/amt;
                        if(c>best){
                            best = c;
                            bindingOutIdx[i] = p;
                        }
                    }
                }
                extCrafts[i] = best;
            }
        }
        // Identify byproduct-driven recycler nodes inside the SCC:
        // A node whose outputs ONLY feed SCC input ports that also have external makeup links
        // (and has no external demand of its own) runs at the rate supplied by its internal SCC input(s).
        boolean[] byproductDriven = new boolean[k];
        for(int i = 0; i<k; i++){
            if(extCrafts[i]>1e-12)continue;
            GraphNode n = scc.get(i);
            if(!(n instanceof MachineGraphNode))continue;
            boolean hasInternalOut = false;
            boolean allInternalOutsHaveExternalMakeup = true;
            for(GraphLink l : outgoingByNode.get(n)){
                if(!sccSet.contains(l.targetNode))continue;
                hasInternalOut = true;
                boolean hasExtMakeup = false;
                for(GraphLink inL : getIncomingLinksForPort(incomingByNode.get(l.targetNode), l.targetPortId)){
                    if(!sccSet.contains(inL.sourceNode)){ hasExtMakeup = true; break; }
                }
                if(!hasExtMakeup){
                    allInternalOutsHaveExternalMakeup = false;
                    break;
                }
            }
            if(hasInternalOut&&allInternalOutsHaveExternalMakeup){
                byproductDriven[i] = true;
            }
        }
        // Solve (I - R) * x = d where R[i][j] is crafts of i driven by crafts of j via internal SCC links
        double[] x = new double[k];
        boolean solved = false;
        for(int pass = 0; pass<Math.min(4, k+1); pass++){
            double[][] A = new double[k][k];
            double[] b = new double[k];
            for(int i = 0; i<k; i++){
                A[i][i] = 1.0;
                b[i] = extCrafts[i];
            }
            // Byproduct-driven nodes: x[i] = sum of internal SCC byproduct supply / inAmt
            for(int i = 0; i<k; i++){
                if(!byproductDriven[i])continue;
                MachineGraphNode mRec = (MachineGraphNode)scc.get(i);
                List<net.ncplanner.plannerator.ncpf.NCPFElementStack> recIns = mRec.getCachedInputs();
                for(int inIdx = 0; inIdx<mRec.inputPorts.size()&&inIdx<recIns.size(); inIdx++){
                    int inAmt = recIns.get(inIdx).amount;
                    if(inAmt<=0)continue;
                    NodePort inPort = mRec.inputPorts.get(inIdx);
                    for(GraphLink l : getIncomingLinksForPort(incomingByNode.get(mRec), inPort.id)){
                        if(!sccSet.contains(l.sourceNode)||!(l.sourceNode instanceof MachineGraphNode))continue;
                        int srcI = idxMap.get(l.sourceNode);
                        MachineGraphNode mSrc = (MachineGraphNode)l.sourceNode;
                        int srcP = mSrc.outputPorts.indexOf(l.getSourcePort());
                        if(srcP>=0&&srcP<mSrc.getCachedOutputs().size()){
                            int srcOutAmt = mSrc.getCachedOutputs().get(srcP).amount;
                            if(srcOutAmt>0){
                                A[i][srcI] -= (double)srcOutAmt/inAmt;
                            }
                        }
                    }
                    break;
                }
            }
            // Demand-driven internal SCC links (ports without external makeup)
            for(int j = 0; j<k; j++){
                GraphNode dst = scc.get(j);
                if(!(dst instanceof MachineGraphNode)||byproductDriven[j])continue;
                MachineGraphNode mDst = (MachineGraphNode)dst;
                List<net.ncplanner.plannerator.ncpf.NCPFElementStack> ins = mDst.getCachedInputs();
                for(int inIdx = 0; inIdx<mDst.inputPorts.size()&&inIdx<ins.size(); inIdx++){
                    NodePort inPort = mDst.inputPorts.get(inIdx);
                    int inAmt = ins.get(inIdx).amount;
                    if(inAmt<=0)continue;
                    List<GraphLink> inLinks = getIncomingLinksForPort(incomingByNode.get(dst), inPort.id);
                    List<GraphLink> internalLinks = new ArrayList<>();
                    boolean hasExternalMakeup = false;
                    for(GraphLink l : inLinks){
                        if(sccSet.contains(l.sourceNode))internalLinks.add(l);
                        else hasExternalMakeup = true;
                    }
                    if(internalLinks.isEmpty()||hasExternalMakeup)continue;
                    double shareDenom = internalLinks.size();
                    for(GraphLink l : internalLinks){
                        int i = idxMap.get(l.sourceNode);
                        if(byproductDriven[i]||!(l.sourceNode instanceof MachineGraphNode))continue;
                        MachineGraphNode mSrc = (MachineGraphNode)l.sourceNode;
                        int pIdx = mSrc.outputPorts.indexOf(l.getSourcePort());
                        if(pIdx!=bindingOutIdx[i])continue;
                        List<net.ncplanner.plannerator.ncpf.NCPFElementStack> srcOuts = mSrc.getCachedOutputs();
                        if(pIdx>=0&&pIdx<srcOuts.size()&&srcOuts.get(pIdx).amount>0){
                            double coeff = (inAmt/shareDenom)/srcOuts.get(pIdx).amount;
                            A[i][j] -= coeff;
                        }
                    }
                }
            }
            double[] candidate = solveLinearSystem(A, b);
            if(candidate==null){
                solved = false;
                break;
            }
            boolean valid = true;
            for(int i = 0; i<k; i++){
                if(Double.isNaN(candidate[i])||Double.isInfinite(candidate[i])||candidate[i]<-1e-7||candidate[i]>1e12){
                    valid = false;
                    break;
                }
            }
            if(!valid){
                solved = false;
                break;
            }
            x = candidate;
            solved = true;
            // Check if any multi-output machine has a different binding output port under x
            boolean changedBinding = false;
            for(int i = 0; i<k; i++){
                GraphNode n = scc.get(i);
                if(!(n instanceof MachineGraphNode))continue;
                MachineGraphNode m = (MachineGraphNode)n;
                List<net.ncplanner.plannerator.ncpf.NCPFElementStack> outs = m.getCachedOutputs();
                if(outs.size()<=1)continue;
                int bestP = bindingOutIdx[i];
                double bestCrafts = x[i];
                for(int p = 0; p<m.outputPorts.size()&&p<outs.size(); p++){
                    int outAmt = outs.get(p).amount;
                    if(outAmt<=0)continue;
                    double totalOutDemand = m.outputPorts.get(p).demandedRate;
                    for(GraphLink l : outgoingByNode.get(n)){
                        if(!l.sourcePortId.equals(m.outputPorts.get(p).id)||!sccSet.contains(l.targetNode))continue;
                        if(l.targetNode instanceof MachineGraphNode){
                            MachineGraphNode mDst = (MachineGraphNode)l.targetNode;
                            int j = idxMap.get(l.targetNode);
                            int inIdx = mDst.inputPorts.indexOf(l.getTargetPort());
                            if(inIdx>=0&&inIdx<mDst.getCachedInputs().size()){
                                int inLinksCount = Math.max(1, getIncomingLinksForPort(incomingByNode.get(mDst), l.targetPortId).size());
                                totalOutDemand += (mDst.getCachedInputs().get(inIdx).amount*x[j])/inLinksCount;
                            }
                        }
                    }
                    double c = totalOutDemand/outAmt;
                    if(c>bestCrafts+1e-7){
                        bestCrafts = c;
                        bestP = p;
                    }
                }
                if(bestP!=bindingOutIdx[i]){
                    bindingOutIdx[i] = bestP;
                    changedBinding = true;
                }
            }
            if(!changedBinding)break;
        }
        if(!solved){
            unsustainableNodes.addAll(scc);
            System.arraycopy(extCrafts, 0, x, 0, k);
        }
        // Apply solved crafts/tick to all SCC nodes and propagate ONLY net external makeup upstream
        for(int i = 0; i<k; i++){
            GraphNode n = scc.get(i);
            if(!(n instanceof MachineGraphNode))continue;
            MachineGraphNode m = (MachineGraphNode)n;
            double crafts = Math.max(0, x[i]);
            List<net.ncplanner.plannerator.ncpf.NCPFElementStack> outs = m.getCachedOutputs();
            for(int p = 0; p<m.outputPorts.size()&&p<outs.size(); p++){
                m.outputPorts.get(p).demandedRate = Math.max(m.outputPorts.get(p).demandedRate, outs.get(p).amount*crafts);
            }
            List<net.ncplanner.plannerator.ncpf.NCPFElementStack> ins = m.getCachedInputs();
            for(int inIdx = 0; inIdx<m.inputPorts.size()&&inIdx<ins.size(); inIdx++){
                NodePort inPort = m.inputPorts.get(inIdx);
                double totalInDemand = ins.get(inIdx).amount*crafts;
                inPort.demandedRate = totalInDemand;
                // Subtract recycled supply coming from internal SCC links before asking external producers
                double recycledIn = 0;
                List<GraphLink> inLinks = getIncomingLinksForPort(incomingByNode.get(n), inPort.id);
                for(GraphLink l : inLinks){
                    if(sccSet.contains(l.sourceNode)&&l.sourceNode instanceof MachineGraphNode){
                        MachineGraphNode mSrc = (MachineGraphNode)l.sourceNode;
                        int srcI = idxMap.get(l.sourceNode);
                        int srcP = mSrc.outputPorts.indexOf(l.getSourcePort());
                        if(srcP>=0&&srcP<mSrc.getCachedOutputs().size()){
                            recycledIn += mSrc.getCachedOutputs().get(srcP).amount*Math.max(0, x[srcI]);
                        }
                    }
                }
                double netExternalDemand = Math.max(0, totalInDemand-recycledIn);
                distributePortDemandBackward(n, inPort, netExternalDemand, incomingByNode, sccSet);
            }
        }
    }
    private void distributePortDemandBackward(
            GraphNode node,
            NodePort inPort,
            double demand,
            Map<GraphNode, List<GraphLink>> incomingByNode,
            Set<GraphNode> excludeSources){
        if(demand<=1e-12)return;
        List<GraphLink> portLinks = new ArrayList<>();
        for(GraphLink l : incomingByNode.get(node)){
            if(!l.targetPortId.equals(inPort.id))continue;
            if(excludeSources!=null&&excludeSources.contains(l.sourceNode))continue;
            portLinks.add(l);
        }
        if(portLinks.isEmpty())return;
        if(portLinks.size()==1){
            NodePort src = portLinks.get(0).getSourcePort();
            if(src!=null)src.demandedRate += demand;
            return;
        }
        double totalCap = 0;
        for(GraphLink l : portLinks){
            NodePort src = l.getSourcePort();
            if(src!=null&&src.rate>0)totalCap += src.rate;
        }
        for(GraphLink l : portLinks){
            NodePort src = l.getSourcePort();
            if(src==null)continue;
            double share = (totalCap>0&&src.rate>0)?(demand*(src.rate/totalCap)):(demand/portLinks.size());
            src.demandedRate += share;
        }
    }
    private List<GraphLink> getIncomingLinksForPort(List<GraphLink> links, String portId){
        List<GraphLink> res = new ArrayList<>();
        if(links==null)return res;
        for(GraphLink l : links){
            if(l.targetPortId.equals(portId))res.add(l);
        }
        return res;
    }
    private List<List<GraphNode>> computeTarjanSCCs(List<GraphNode> nodes, Map<GraphNode, List<GraphLink>> outgoingByNode){
        List<List<GraphNode>> sccs = new ArrayList<>();
        Map<GraphNode, Integer> index = new HashMap<>();
        Map<GraphNode, Integer> lowlink = new HashMap<>();
        Set<GraphNode> onStack = new HashSet<>();
        ArrayDeque<GraphNode> stack = new ArrayDeque<>();
        int[] currentIndex = {0};
        for(GraphNode v : nodes){
            if(!index.containsKey(v)){
                tarjanDFS(v, outgoingByNode, index, lowlink, onStack, stack, currentIndex, sccs);
            }
        }
        return sccs;
    }
    private void tarjanDFS(
            GraphNode v,
            Map<GraphNode, List<GraphLink>> outgoingByNode,
            Map<GraphNode, Integer> index,
            Map<GraphNode, Integer> lowlink,
            Set<GraphNode> onStack,
            ArrayDeque<GraphNode> stack,
            int[] currentIndex,
            List<List<GraphNode>> sccs){
        int idx = currentIndex[0]++;
        index.put(v, idx);
        lowlink.put(v, idx);
        stack.push(v);
        onStack.add(v);
        List<GraphLink> outLinks = outgoingByNode.get(v);
        if(outLinks!=null){
            for(GraphLink l : outLinks){
                GraphNode w = l.targetNode;
                if(w==null)continue;
                if(!index.containsKey(w)){
                    tarjanDFS(w, outgoingByNode, index, lowlink, onStack, stack, currentIndex, sccs);
                    lowlink.put(v, Math.min(lowlink.get(v), lowlink.get(w)));
                }else if(onStack.contains(w)){
                    lowlink.put(v, Math.min(lowlink.get(v), index.get(w)));
                }
            }
        }
        if(lowlink.get(v).equals(index.get(v))){
            List<GraphNode> scc = new ArrayList<>();
            while(true){
                GraphNode w = stack.pop();
                onStack.remove(w);
                scc.add(w);
                if(w==v)break;
            }
            sccs.add(scc);
        }
    }
    private static double[] solveLinearSystem(double[][] A, double[] b){
        int n = b.length;
        double[][] M = new double[n][n+1];
        for(int i = 0; i<n; i++){
            System.arraycopy(A[i], 0, M[i], 0, n);
            M[i][n] = b[i];
        }
        for(int col = 0; col<n; col++){
            int pivot = col;
            double maxAbs = Math.abs(M[col][col]);
            for(int row = col+1; row<n; row++){
                double v = Math.abs(M[row][col]);
                if(v>maxAbs){
                    maxAbs = v;
                    pivot = row;
                }
            }
            if(maxAbs<1e-12)return null;
            if(pivot!=col){
                double[] tmp = M[col];
                M[col] = M[pivot];
                M[pivot] = tmp;
            }
            double diag = M[col][col];
            for(int row = col+1; row<n; row++){
                double factor = M[row][col]/diag;
                for(int c = col; c<=n; c++){
                    M[row][c] -= factor*M[col][c];
                }
            }
        }
        double[] x = new double[n];
        for(int row = n-1; row>=0; row--){
            double sum = M[row][n];
            for(int c = row+1; c<n; c++){
                sum -= M[row][c]*x[c];
            }
            x[row] = sum/M[row][row];
        }
        return x;
    }
}
