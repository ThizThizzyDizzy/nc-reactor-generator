package net.ncplanner.plannerator.multiblock.overhaul.heatexchanger;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Predicate;
import net.ncplanner.plannerator.multiblock.BlockPos;
import net.ncplanner.plannerator.multiblock.Direction;
import org.joml.Vector3d;
/** Direct port of NuclearCraft Overhauled's HeatExchangerFlowHelper. */
public final class HeatExchangerFlowHelper{
    private HeatExchangerFlowHelper(){}
    public static Map<BlockPos, Set<Vector3d>> getFlowMap(
            Set<BlockPos> inletPosSet,
            Set<BlockPos> outletPosSet,
            Function<BlockPos, Function<Direction, TubeSetting>> connectionsFunction,
            Predicate<TubeSetting> openPredicate,
            BiPredicate<BlockPos, Direction> spacePredicate){
        Map<BlockPos, Set<Vector3d>> flowMap = new HashMap<>();
        if(inletPosSet.isEmpty()||outletPosSet.isEmpty())return flowMap;

        Map<BlockPos, Map<BlockPos, Integer>> inletDistanceMap = new HashMap<>();
        Map<BlockPos, Map<BlockPos, Integer>> outletDistanceMap = new HashMap<>();

        for(BlockPos inletPos : inletPosSet){
            inletDistanceMap.put(inletPos, getDistanceMap(inletPos, connectionsFunction, openPredicate, spacePredicate));
        }
        for(BlockPos outletPos : outletPosSet){
            outletDistanceMap.put(outletPos, getReverseDistanceMap(outletPos, connectionsFunction, openPredicate, spacePredicate));
        }

        for(BlockPos inletPos : inletPosSet){
            Map<BlockPos, Integer> fromInlet = inletDistanceMap.get(inletPos);
            if(fromInlet==null||fromInlet.isEmpty())continue;
            for(BlockPos outletPos : outletPosSet){
                Map<BlockPos, Integer> toOutlet = outletDistanceMap.get(outletPos);
                if(toOutlet==null||toOutlet.isEmpty())continue;
                int shortestPathLength = Integer.MAX_VALUE;
                for(Map.Entry<BlockPos, Integer> entry : fromInlet.entrySet()){
                    Integer outDist = toOutlet.get(entry.getKey());
                    if(outDist!=null){
                        shortestPathLength = Math.min(shortestPathLength, entry.getValue()+outDist);
                    }
                }
                if(shortestPathLength!=Integer.MAX_VALUE){
                    addShortestPathDirs(flowMap, inletPos, outletPos, fromInlet, toOutlet, shortestPathLength, connectionsFunction, openPredicate, spacePredicate);
                }
            }
        }
        return flowMap;
    }
    private static Map<BlockPos, Integer> getDistanceMap(
            BlockPos inletPos,
            Function<BlockPos, Function<Direction, TubeSetting>> connectionsFunction,
            Predicate<TubeSetting> openPredicate,
            BiPredicate<BlockPos, Direction> spacePredicate){
        Map<BlockPos, Integer> distanceMap = new HashMap<>();
        Queue<BlockPos> queue = new ArrayDeque<>();
        for(Direction dir : Direction.values()){
            if(isTraversableDir(inletPos, dir, connectionsFunction, openPredicate, spacePredicate)){
                BlockPos offsetPos = inletPos.offset(dir);
                if(!distanceMap.containsKey(offsetPos)){
                    distanceMap.put(offsetPos, 1);
                    queue.add(offsetPos);
                }
            }
        }
        while(!queue.isEmpty()){
            BlockPos pos = queue.poll();
            int dist = distanceMap.get(pos);
            for(Direction dir : Direction.values()){
                if(isTraversableDir(pos, dir, connectionsFunction, openPredicate, spacePredicate)){
                    BlockPos offsetPos = pos.offset(dir);
                    if(!distanceMap.containsKey(offsetPos)){
                        distanceMap.put(offsetPos, dist+1);
                        queue.add(offsetPos);
                    }
                }
            }
        }
        return distanceMap;
    }
    private static Map<BlockPos, Integer> getReverseDistanceMap(
            BlockPos outletPos,
            Function<BlockPos, Function<Direction, TubeSetting>> connectionsFunction,
            Predicate<TubeSetting> openPredicate,
            BiPredicate<BlockPos, Direction> spacePredicate){
        Map<BlockPos, Integer> distanceMap = new HashMap<>();
        Queue<BlockPos> queue = new ArrayDeque<>();
        for(Direction dirFromOutletToSpace : Direction.values()){
            BlockPos spacePos = outletPos.offset(dirFromOutletToSpace);
            Direction dirFromSpaceToOutlet = dirFromOutletToSpace.getOpposite();
            if(spacePredicate.test(spacePos, dirFromOutletToSpace)&&isOpenDir(spacePos, dirFromSpaceToOutlet, connectionsFunction, openPredicate)){
                if(!distanceMap.containsKey(spacePos)){
                    distanceMap.put(spacePos, 1);
                    queue.add(spacePos);
                }
            }
        }
        while(!queue.isEmpty()){
            BlockPos pos = queue.poll();
            int dist = distanceMap.get(pos);
            for(Direction dirFromPosToPrevious : Direction.values()){
                BlockPos previousPos = pos.offset(dirFromPosToPrevious);
                Direction dirFromPreviousToPos = dirFromPosToPrevious.getOpposite();
                if(spacePredicate.test(previousPos, dirFromPosToPrevious)&&isTraversableDir(previousPos, dirFromPreviousToPos, connectionsFunction, openPredicate, spacePredicate)){
                    if(!distanceMap.containsKey(previousPos)){
                        distanceMap.put(previousPos, dist+1);
                        queue.add(previousPos);
                    }
                }
            }
        }
        return distanceMap;
    }
    private static void addShortestPathDirs(
            Map<BlockPos, Set<Vector3d>> flowMap,
            BlockPos inletPos,
            BlockPos outletPos,
            Map<BlockPos, Integer> fromInlet,
            Map<BlockPos, Integer> toOutlet,
            int shortestPathLength,
            Function<BlockPos, Function<Direction, TubeSetting>> connectionsFunction,
            Predicate<TubeSetting> openPredicate,
            BiPredicate<BlockPos, Direction> spacePredicate){
        for(Map.Entry<BlockPos, Integer> entry : fromInlet.entrySet()){
            BlockPos pos = entry.getKey();
            int inletDist = entry.getValue();
            Integer outletDistObj = toOutlet.get(pos);
            if(outletDistObj==null||inletDist+outletDistObj!=shortestPathLength)continue;
            List<BlockPos> incoming = getIncomingPosList(pos, inletPos, fromInlet, toOutlet, connectionsFunction, openPredicate, spacePredicate);
            List<BlockPos> outgoing = getOutgoingPosList(pos, outletPos, fromInlet, toOutlet, connectionsFunction, openPredicate, spacePredicate);
            if(incoming.isEmpty()||outgoing.isEmpty())continue;
            Set<Vector3d> vecs = flowMap.computeIfAbsent(pos, k -> new HashSet<>());
            for(BlockPos inPos : incoming){
                for(BlockPos outPos : outgoing){
                    Vector3d v = new Vector3d(outPos.x-inPos.x, outPos.y-inPos.y, outPos.z-inPos.z);
                    if(v.lengthSquared()>0)v.normalize();
                    vecs.add(v);
                }
            }
        }
    }
    private static List<BlockPos> getIncomingPosList(
            BlockPos pos, BlockPos inletPos,
            Map<BlockPos, Integer> fromInlet, Map<BlockPos, Integer> toOutlet,
            Function<BlockPos, Function<Direction, TubeSetting>> connectionsFunction,
            Predicate<TubeSetting> openPredicate,
            BiPredicate<BlockPos, Direction> spacePredicate){
        List<BlockPos> list = new ArrayList<>();
        int inletDist = fromInlet.get(pos);
        int outletDist = toOutlet.get(pos);
        for(Direction dirFromPosToIncoming : Direction.values()){
            BlockPos incomingPos = pos.offset(dirFromPosToIncoming);
            Direction dirFromIncomingToPos = dirFromPosToIncoming.getOpposite();
            if(incomingPos.equals(inletPos)){
                if(inletDist==1&&isTraversableDir(incomingPos, dirFromIncomingToPos, connectionsFunction, openPredicate, spacePredicate)){
                    list.add(incomingPos);
                }
                continue;
            }
            Integer inInlet = fromInlet.get(incomingPos);
            Integer inOutlet = toOutlet.get(incomingPos);
            if(inInlet!=null&&inOutlet!=null&&inInlet==inletDist-1&&inOutlet==outletDist+1
                    &&isTraversableDir(incomingPos, dirFromIncomingToPos, connectionsFunction, openPredicate, spacePredicate)){
                list.add(incomingPos);
            }
        }
        return list;
    }
    private static List<BlockPos> getOutgoingPosList(
            BlockPos pos, BlockPos outletPos,
            Map<BlockPos, Integer> fromInlet, Map<BlockPos, Integer> toOutlet,
            Function<BlockPos, Function<Direction, TubeSetting>> connectionsFunction,
            Predicate<TubeSetting> openPredicate,
            BiPredicate<BlockPos, Direction> spacePredicate){
        List<BlockPos> list = new ArrayList<>();
        int inletDist = fromInlet.get(pos);
        int outletDist = toOutlet.get(pos);
        for(Direction dirFromPosToOutgoing : Direction.values()){
            BlockPos outgoingPos = pos.offset(dirFromPosToOutgoing);
            if(outgoingPos.equals(outletPos)){
                if(outletDist==1&&isOpenDir(pos, dirFromPosToOutgoing, connectionsFunction, openPredicate)){
                    list.add(outgoingPos);
                }
                continue;
            }
            Integer outInlet = fromInlet.get(outgoingPos);
            Integer outOutlet = toOutlet.get(outgoingPos);
            if(outInlet!=null&&outOutlet!=null&&outInlet==inletDist+1&&outOutlet==outletDist-1
                    &&isTraversableDir(pos, dirFromPosToOutgoing, connectionsFunction, openPredicate, spacePredicate)){
                list.add(outgoingPos);
            }
        }
        return list;
    }
    private static boolean isTraversableDir(
            BlockPos pos, Direction dir,
            Function<BlockPos, Function<Direction, TubeSetting>> connectionsFunction,
            Predicate<TubeSetting> openPredicate,
            BiPredicate<BlockPos, Direction> spacePredicate){
        return isOpenDir(pos, dir, connectionsFunction, openPredicate)&&spacePredicate.test(pos.offset(dir), dir);
    }
    private static boolean isOpenDir(
            BlockPos pos, Direction dir,
            Function<BlockPos, Function<Direction, TubeSetting>> connectionsFunction,
            Predicate<TubeSetting> openPredicate){
        Function<Direction, TubeSetting> connections = connectionsFunction.apply(pos);
        return connections==null||openPredicate.test(connections.apply(dir));
    }
    public static Vector3d averageNormalized(Set<Vector3d> vecs){
        Vector3d sum = new Vector3d();
        for(Vector3d v : vecs)sum.add(v);
        if(sum.lengthSquared()>1e-12)sum.normalize();
        return sum;
    }
}
