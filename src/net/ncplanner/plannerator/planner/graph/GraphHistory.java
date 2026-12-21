package net.ncplanner.plannerator.planner.graph;
import java.util.ArrayDeque;
import java.util.List;
import net.ncplanner.plannerator.multiblock.Multiblock;
import net.ncplanner.plannerator.ncpf.io.NCPFObject;
import net.ncplanner.plannerator.planner.ncpf.module.ProcessingGraphModule;
/**
 * Snapshot-based Undo/Redo history for {@link ProcessingGraph}.
 * Uses {@link ProcessingGraphModule} NCPF serialization so every compound edit
 * (suggestions, node moves, config edits, auto-layout, deletes) is restored identically.
 */
public class GraphHistory{
    private static final int MAX_HISTORY = 64;
    private final ArrayDeque<NCPFObject> undoStack = new ArrayDeque<>();
    private final ArrayDeque<NCPFObject> redoStack = new ArrayDeque<>();
    public void clear(){
        undoStack.clear();
        redoStack.clear();
    }
    public boolean canUndo(){
        return !undoStack.isEmpty();
    }
    public boolean canRedo(){
        return !redoStack.isEmpty();
    }
    public void pushSnapshot(ProcessingGraph graph, List<Multiblock> multiblocks){
        undoStack.push(capture(graph, multiblocks));
        while(undoStack.size()>MAX_HISTORY){
            undoStack.removeLast();
        }
        redoStack.clear();
    }
    public boolean undo(ProcessingGraph graph, List<Multiblock> multiblocks){
        if(undoStack.isEmpty())return false;
        redoStack.push(capture(graph, multiblocks));
        NCPFObject prev = undoStack.pop();
        restore(prev, graph, multiblocks);
        return true;
    }
    public boolean redo(ProcessingGraph graph, List<Multiblock> multiblocks){
        if(redoStack.isEmpty())return false;
        undoStack.push(capture(graph, multiblocks));
        NCPFObject next = redoStack.pop();
        restore(next, graph, multiblocks);
        return true;
    }
    private NCPFObject capture(ProcessingGraph graph, List<Multiblock> multiblocks){
        ProcessingGraphModule mod = new ProcessingGraphModule();
        mod.writeFromGraph(graph, multiblocks);
        NCPFObject obj = new NCPFObject();
        mod.convertToObject(obj);
        return obj;
    }
    private void restore(NCPFObject obj, ProcessingGraph graph, List<Multiblock> multiblocks){
        ProcessingGraphModule mod = new ProcessingGraphModule();
        mod.convertFromObject(obj);
        mod.readIntoGraph(graph, multiblocks);
    }
}
