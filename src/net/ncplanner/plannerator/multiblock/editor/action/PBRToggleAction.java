package net.ncplanner.plannerator.multiblock.editor.action;
import java.util.ArrayList;
import net.ncplanner.plannerator.multiblock.AbstractBlock;
import net.ncplanner.plannerator.multiblock.editor.Action;
import net.ncplanner.plannerator.multiblock.overhaul.fissionpbr.Block;
import net.ncplanner.plannerator.multiblock.overhaul.fissionpbr.OverhaulPBR;
public class PBRToggleAction extends Action<OverhaulPBR>{
    private final Block block;
    private boolean was;
    public PBRToggleAction(Block block){
        this.block = block;
    }
    @Override
    public void doApply(OverhaulPBR multiblock, boolean allowUndo){
        if(allowUndo)was = block.isToggled();
        block.setToggled(!block.isToggled());
    }
    @Override
    public void doUndo(OverhaulPBR multiblock){
        block.setToggled(was);
    }
    @Override
    public void getAffectedBlocks(OverhaulPBR multiblock, ArrayList<AbstractBlock> blocks){
        blocks.add(multiblock.getBlock(block.pos));
    }
}
