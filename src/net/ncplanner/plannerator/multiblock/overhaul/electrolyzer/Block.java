package net.ncplanner.plannerator.multiblock.overhaul.electrolyzer;
import java.util.ArrayList;
import java.util.function.Function;
import net.ncplanner.plannerator.graphics.PlanneratorRenderer;
import net.ncplanner.plannerator.multiblock.AbstractBlock;
import net.ncplanner.plannerator.multiblock.BlockPos;
import net.ncplanner.plannerator.multiblock.Direction;
import net.ncplanner.plannerator.multiblock.Multiblock;
import net.ncplanner.plannerator.multiblock.configuration.IBlockRecipe;
import net.ncplanner.plannerator.ncpf.NCPFConfigurationContainer;
import net.ncplanner.plannerator.ncpf.NCPFElement;
import net.ncplanner.plannerator.planner.Core;
import net.ncplanner.plannerator.planner.ncpf.configuration.overhaulElectrolyzer.BlockElement;
public class Block extends AbstractBlock{
    public BlockElement template;
    public boolean valid;
    public Block(NCPFConfigurationContainer configuration, BlockPos pos, BlockElement template){
        super(configuration, pos);
        if(template==null)throw new IllegalArgumentException("Cannot create null block!");
        this.template = template;
    }
    @Override
    public AbstractBlock newInstance(BlockPos pos){
        return new Block(getConfiguration(), pos, template);
    }
    @Override
    public void copyProperties(AbstractBlock other){
        ((Block)other).valid = valid;
    }
    @Override
    public NCPFElement getTemplate(){
        return template;
    }
    @Override
    public void clearData(){
        valid = false;
    }
    @Override
    public String getTooltip(Multiblock multiblock){
        String tip = getName();
        if(isController())tip+="\nController "+(valid?"Valid":"Invalid");
        if(isCasing())tip+="\nCasing "+(valid?"Valid":"Invalid");
        if(template.processPort!=null)tip+="\n"+(template.processPort.output?"Output":"Input")+" Port "+(valid?"Valid":"Invalid");
        if(template.cathode!=null)tip+="\nCathode efficiency: "+template.cathode.efficiency;
        if(template.anode!=null)tip+="\nAnode efficiency: "+template.anode.efficiency;
        if(template.diaphragm!=null)tip+="\nDiaphragm efficiency: "+template.diaphragm.efficiency+"\nContact factor: "+template.diaphragm.contactFactor;
        return tip;
    }
    public boolean isController(){return template.controller!=null;}
    public boolean isCasing(){
        return template.casing!=null||isController()||template.cathodeTerminal!=null||template.anodeTerminal!=null
                ||template.port!=null||template.powerPort!=null||template.processPort!=null||template.reservoirPort!=null;
    }
    @Override
    public void renderOverlay(PlanneratorRenderer renderer, float x, float y, float z, float width, float height, float depth, Multiblock multiblock, Function<Direction, Boolean> faceRenderFunc){
        if(!isValid()){
            drawOutline(renderer, x, y, z, width, height, depth, Core.theme.getBlockColorOutlineInvalid(), faceRenderFunc);
        }
    }
    @Override
    public boolean isValid(){
        return valid;
    }
    @Override
    public boolean isActive(){
        return isValid();
    }
    @Override
    public boolean isCore(){
        return false;
    }
    @Override
    public boolean canRequire(AbstractBlock other){
        return false;
    }
    @Override
    public boolean canGroup(){
        return false;
    }
    @Override
    public boolean canBeQuickReplaced(){
        return !isCasing();
    }
    @Override
    public AbstractBlock copy(){
        Block copy = new Block(getConfiguration(), pos, template);
        copy.valid = valid;
        return copy;
    }
    @Override
    public ArrayList<? extends IBlockRecipe> getRecipes(){
        return new ArrayList<>();
    }
    @Override
    public NCPFElement getRecipe(){
        return null;
    }
    @Override
    public void setRecipe(NCPFElement recipe){}
    @Override
    public boolean isToggled(){return template.unToggled!=null;}
    @Override
    public void setToggled(boolean toggled){
        if(toggled==isToggled())return;
        BlockElement replacement = toggled?template.toggled:template.unToggled;
        if(replacement!=null)template = replacement;
    }

}
