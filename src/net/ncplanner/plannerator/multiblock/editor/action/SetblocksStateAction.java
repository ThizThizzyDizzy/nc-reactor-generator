package net.ncplanner.plannerator.multiblock.editor.action;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.ncplanner.plannerator.multiblock.AbstractBlock;
import net.ncplanner.plannerator.multiblock.BlockPos;
import net.ncplanner.plannerator.multiblock.Multiblock;
import net.ncplanner.plannerator.multiblock.editor.Action;
/** Batch action applying distinct per-position block states (or erasures) as a single undoable operation. */
public class SetblocksStateAction extends Action<Multiblock>{
    public final LinkedHashMap<BlockPos, AbstractBlock> blocks = new LinkedHashMap<>();
    private final HashMap<BlockPos, AbstractBlock> was = new HashMap<>();
    public SetblocksStateAction put(BlockPos pos, AbstractBlock block){
        blocks.put(pos, block==null?null:block.copy());
        return this;
    }
    public boolean isEmpty(){
        return blocks.isEmpty();
    }
    @Override
    public void doApply(Multiblock multiblock, boolean allowUndo){
        if(allowUndo)was.clear();
        for(Map.Entry<BlockPos, AbstractBlock> entry : blocks.entrySet()){
            BlockPos loc = entry.getKey();
            if(allowUndo){
                AbstractBlock prev = multiblock.getBlock(loc);
                was.put(loc, prev==null?null:prev.copy());
            }
            AbstractBlock next = entry.getValue();
            multiblock.setBlock(loc, next==null?null:next.copy());
        }
    }
    @Override
    public void doUndo(Multiblock multiblock){
        for(Map.Entry<BlockPos, AbstractBlock> entry : was.entrySet()){
            AbstractBlock prev = entry.getValue();
            multiblock.setBlockExact(entry.getKey(), prev==null?null:prev.copy());
        }
    }
    @Override
    public void getAffectedBlocks(Multiblock multiblock, ArrayList<AbstractBlock> affected){
        for(BlockPos loc : blocks.keySet()){
            AbstractBlock b = multiblock.getBlock(loc);
            if(b!=null)affected.add(b);
        }
    }
}
