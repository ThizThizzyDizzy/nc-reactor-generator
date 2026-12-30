package net.ncplanner.plannerator.multiblock.editor.action;
import java.util.ArrayList;
import java.util.HashMap;
import net.ncplanner.plannerator.multiblock.AbstractBlock;
import net.ncplanner.plannerator.multiblock.editor.Action;
import net.ncplanner.plannerator.multiblock.overhaul.fissionpbr.Block;
import net.ncplanner.plannerator.multiblock.overhaul.fissionpbr.OverhaulPBR;
public class PBRAllShieldsAction extends Action<OverhaulPBR>{
    private HashMap<Block, Boolean> was = new HashMap<>();
    private final boolean close;
    public PBRAllShieldsAction(boolean close){
        this.close = close;
    }
    private boolean isAnyShield(Block b){
        return b.template.neutronShield!=null||(b.template.unToggled!=null&&b.template.unToggled.neutronShield!=null);
    }
    @Override
    public void doApply(OverhaulPBR multiblock, boolean allowUndo){
        for(Block b : multiblock.getBlocks()){
            if(isAnyShield(b)){
                if(allowUndo)was.put(b, b.isToggled());
                b.setToggled(close);
            }
        }
    }
    @Override
    public void doUndo(OverhaulPBR multiblock){
        for(Block b : was.keySet()){
            b.setToggled(was.get(b));
        }
    }
    @Override
    public void getAffectedBlocks(OverhaulPBR multiblock, ArrayList<AbstractBlock> blocks){
        for(Block block : multiblock.getBlocks()){
            if(isAnyShield(block))blocks.add(block);
        }
    }
}
