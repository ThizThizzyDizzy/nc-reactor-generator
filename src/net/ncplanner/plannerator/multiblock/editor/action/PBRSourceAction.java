package net.ncplanner.plannerator.multiblock.editor.action;
import java.util.ArrayList;
import net.ncplanner.plannerator.multiblock.AbstractBlock;
import net.ncplanner.plannerator.multiblock.BlockPos;
import net.ncplanner.plannerator.multiblock.editor.Action;
import net.ncplanner.plannerator.multiblock.overhaul.fissionpbr.Block;
import net.ncplanner.plannerator.multiblock.overhaul.fissionpbr.OverhaulPBR;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulPBR.BlockElement;
public class PBRSourceAction extends Action<OverhaulPBR>{
    private final Block chamber;
    private BlockPos pWas;
    private Block was;
    private final BlockElement source;
    public PBRSourceAction(Block chamber, BlockElement source){
        this.chamber = chamber;
        this.source = source;
    }
    @Override
    public void doApply(OverhaulPBR multiblock, boolean allowUndo){
        if(chamber.source!=null){
            if(allowUndo){
                pWas = chamber.source.pos;
                was = chamber.source;
            }
            multiblock.setBlock(chamber.source.pos, source==null?null:new Block(multiblock.getConfiguration(), chamber.source.pos, source));
        }else{
            if(source==null)return;
            Block bWas = chamber.addNeutronSource(multiblock, source);
            if(bWas==null)return;
            if(allowUndo){
                pWas = bWas.pos;
                was = bWas.template.neutronSource!=null?null:bWas;
            }
        }
    }
    @Override
    public void doUndo(OverhaulPBR multiblock){
        if(pWas!=null)multiblock.setBlockExact(pWas, was);
    }
    @Override
    public void getAffectedBlocks(OverhaulPBR multiblock, ArrayList<AbstractBlock> blocks){
        blocks.add(multiblock.getBlock(chamber.pos));
    }
}
