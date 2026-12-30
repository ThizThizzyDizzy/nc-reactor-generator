package net.ncplanner.plannerator.multiblock.editor.action;
import java.util.ArrayList;
import net.ncplanner.plannerator.multiblock.AbstractBlock;
import net.ncplanner.plannerator.multiblock.BlockPos;
import net.ncplanner.plannerator.multiblock.Direction;
import net.ncplanner.plannerator.multiblock.editor.Action;
import net.ncplanner.plannerator.multiblock.overhaul.condenser.Block;
import net.ncplanner.plannerator.multiblock.overhaul.condenser.OverhaulCondenser;
public class CondenserTubeAction extends Action<OverhaulCondenser>{
    private final BlockPos pos;
    private final int faceIndex;
    private byte oldSelf;
    private byte newSelf;
    private BlockPos neighborPos;
    private byte oldNeighbor;
    private byte newNeighbor;
    private boolean hasNeighbor;
    public CondenserTubeAction(BlockPos pos, int faceIndex){
        this.pos = pos;
        this.faceIndex = faceIndex;
    }
    @Override
    protected void doApply(OverhaulCondenser multiblock, boolean allowUndo){
        Block block = multiblock.getBlock(pos);
        if(block==null||!block.isTube())return;
        oldSelf = block.tubeSettings[faceIndex];
        boolean nowOpen = !Block.isFaceOpen(oldSelf);
        newSelf = (byte)((oldSelf&~1)|(nowOpen?1:0));
        block.tubeSettings[faceIndex] = newSelf;
        Direction dir = Block.indexToDirection(faceIndex);
        neighborPos = pos.offset(dir);
        Block neighbor = multiblock.contains(neighborPos)?multiblock.getBlock(neighborPos):null;
        if(neighbor!=null&&neighbor.isTube()){
            hasNeighbor = true;
            int opp = Block.oppositeIndex(faceIndex);
            oldNeighbor = neighbor.tubeSettings[opp];
            newNeighbor = (byte)((oldNeighbor&~1)|(nowOpen?1:0));
            neighbor.tubeSettings[opp] = newNeighbor;
        }else{
            hasNeighbor = false;
        }
    }
    @Override
    protected void doUndo(OverhaulCondenser multiblock){
        Block block = multiblock.getBlock(pos);
        if(block!=null&&block.isTube()){
            block.tubeSettings[faceIndex] = oldSelf;
        }
        if(hasNeighbor&&neighborPos!=null){
            Block neighbor = multiblock.getBlock(neighborPos);
            if(neighbor!=null&&neighbor.isTube()){
                neighbor.tubeSettings[Block.oppositeIndex(faceIndex)] = oldNeighbor;
            }
        }
    }
    @Override
    public void getAffectedBlocks(OverhaulCondenser multiblock, ArrayList<AbstractBlock> blocks){
        Block b = multiblock.getBlock(pos);
        if(b!=null)blocks.add(b);
        if(hasNeighbor&&neighborPos!=null){
            Block nb = multiblock.getBlock(neighborPos);
            if(nb!=null)blocks.add(nb);
        }
    }
}
